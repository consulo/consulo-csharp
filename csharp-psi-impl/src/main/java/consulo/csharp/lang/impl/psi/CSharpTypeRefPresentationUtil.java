/*
 * Copyright 2013-2017 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package consulo.csharp.lang.impl.psi;

import consulo.annotation.access.RequiredReadAction;
import consulo.csharp.lang.impl.ide.codeStyle.CSharpCodeGenerationStyle;
import consulo.csharp.lang.impl.psi.source.resolve.type.*;
import consulo.dotnet.DotNetTypes;
import consulo.dotnet.psi.DotNetGenericParameter;
import consulo.dotnet.psi.DotNetGenericParameterListOwner;
import consulo.dotnet.psi.DotNetQualifiedElement;
import consulo.dotnet.psi.DotNetTypeDeclaration;
import consulo.dotnet.psi.resolve.DotNetGenericExtractor;
import consulo.dotnet.psi.resolve.DotNetPointerTypeRef;
import consulo.dotnet.psi.resolve.DotNetTypeRef;
import consulo.dotnet.psi.resolve.DotNetTypeResolveResult;
import consulo.internal.dotnet.msil.decompiler.textBuilder.util.StubBlockUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiNameIdentifierOwner;
import consulo.language.psi.PsiNamedElement;
import consulo.util.lang.BitUtil;

import java.util.HashMap;
import java.util.Map;

/**
 * @author VISTALL
 * @since 2014-09-03
 */
public class CSharpTypeRefPresentationUtil {
    public static Map<String, String> ourTypesAsKeywords = new HashMap<>() {
        {
            put(DotNetTypes.System.Object, "object");
            put(DotNetTypes.System.String, "string");
            put(DotNetTypes.System.SByte, "sbyte");
            put(DotNetTypes.System.Byte, "byte");
            put(DotNetTypes.System.Int16, "short");
            put(DotNetTypes.System.UInt16, "ushort");
            put(DotNetTypes.System.Int32, "int");
            put(DotNetTypes.System.UInt32, "uint");
            put(DotNetTypes.System.Int64, "long");
            put(DotNetTypes.System.UInt64, "ulong");
            put(DotNetTypes.System.Single, "float");
            put(DotNetTypes.System.Double, "double");
            put(DotNetTypes.System.Char, "char");
            put(DotNetTypes.System.Void, "void");
            put(DotNetTypes.System.Boolean, "bool");
            put(DotNetTypes.System.Decimal, "decimal");
        }
    };

    public static final int QUALIFIED_NAME = 1 << 0;
    public static final int TYPE_KEYWORD = 1 << 1;  // replacing types as keywords if in project set
    public static final int NO_GENERIC_ARGUMENTS = 1 << 2;
    public static final int NO_REF = 1 << 3;
    public static final int NULL = 1 << 4;
    public static final int NULLABLE = 1 << 5;
    public static final int FORCE_TYPE_KEYWORD = 1 << 6; // same as TYPE_KEYWORD but without project checking
    public static final int ONLY_VM_QNAME = 1 << 7;

    public static final int QUALIFIED_NAME_WITH_KEYWORD = QUALIFIED_NAME | TYPE_KEYWORD;

    @RequiredReadAction
    public static String buildShortText(DotNetTypeRef typeRef) {
        StringBuilder builder = new StringBuilder();
        appendTypeRef(builder, typeRef, TYPE_KEYWORD | NULLABLE);
        return builder.toString();
    }

    @RequiredReadAction
    public static String buildVmQName(DotNetTypeRef typeRef) {
        StringBuilder builder = new StringBuilder();
        appendTypeRef(builder, typeRef, QUALIFIED_NAME | ONLY_VM_QNAME);
        return builder.toString();
    }

    @RequiredReadAction
    public static String buildText(DotNetTypeRef typeRef) {
        StringBuilder builder = new StringBuilder();
        appendTypeRef(builder, typeRef, QUALIFIED_NAME | NULLABLE);
        return builder.toString();
    }

    @RequiredReadAction
    public static String buildText(DotNetTypeRef typeRef, int flags) {
        StringBuilder builder = new StringBuilder();
        appendTypeRef(builder, typeRef, flags);
        return builder.toString();
    }

    @RequiredReadAction
    public static String buildTextWithKeyword(DotNetTypeRef typeRef) {
        StringBuilder builder = new StringBuilder();
        appendTypeRef(builder, typeRef, QUALIFIED_NAME | TYPE_KEYWORD | NULLABLE);
        return builder.toString();
    }

    @RequiredReadAction
    public static String buildTextWithKeywordAndNull(DotNetTypeRef typeRef) {
        StringBuilder builder = new StringBuilder();
        appendTypeRef(builder, typeRef, QUALIFIED_NAME | TYPE_KEYWORD | NULL | NULLABLE);
        return builder.toString();
    }

    @RequiredReadAction
    private static boolean hasOuterTypeArguments(DotNetTypeDeclaration nested, DotNetGenericExtractor extractor) {
        PsiElement parent = nested.getParent();
        while (parent instanceof DotNetTypeDeclaration outer) {
            for (DotNetGenericParameter parameter : outer.getGenericParameters()) {
                if (extractor.extract(parameter) != null) {
                    return true;
                }
            }
            parent = parent.getParent();
        }
        return false;
    }

    /**
     * The qualified name of the types {@code nested} is nested in, each with its type arguments, and a dot after them.
     */
    @RequiredReadAction
    private static void appendOuterTypes(StringBuilder builder, DotNetTypeDeclaration nested, DotNetGenericExtractor extractor, int flags) {
        if (!(nested.getParent() instanceof DotNetTypeDeclaration outer)) {
            String parentQName = nested.getPresentableParentQName();
            if (parentQName != null && !parentQName.isEmpty()) {
                builder.append(parentQName).append(".");
            }
            return;
        }

        appendOuterTypes(builder, outer, extractor, flags);
        builder.append(outer.getName());

        DotNetGenericParameter[] genericParameters = outer.getGenericParameters();
        if (genericParameters.length > 0) {
            builder.append("<");
            StubBlockUtil.join(
                builder,
                genericParameters,
                (t, v) -> {
                    DotNetTypeRef extractedTypeRef = extractor.extract(v);
                    appendTypeRef(t, extractedTypeRef == null ? new CSharpTypeRefFromGenericParameter(v) : extractedTypeRef, flags);
                },
                ", "
            );
            builder.append(">");
        }
        builder.append(".");
    }

    @RequiredReadAction
    public static void appendTypeRef(StringBuilder builder, DotNetTypeRef typeRef, int flags) {
        if (typeRef == DotNetTypeRef.AUTO_TYPE) {
            builder.append("var");
            return;
        }
        else if (typeRef instanceof CSharpNullTypeRef && BitUtil.isSet(flags, NULL)) {
            builder.append("<null>");
            return;
        }

        if (typeRef instanceof CSharpStaticTypeRef || typeRef instanceof CSharpDynamicTypeRef) {
            builder.append(typeRef.toString());
        }
        else if (typeRef instanceof CSharpArrayTypeRef arrayTypeRef) {
            appendTypeRef(builder, arrayTypeRef.getInnerTypeRef(), flags);
            builder.append("[");
            for (int i = 0; i < arrayTypeRef.getDimensions(); i++) {
                builder.append(",");
            }
            builder.append("]");
        }
        else if (typeRef instanceof CSharpRefTypeRef refTypeRef) {
            if (!BitUtil.isSet(flags, NO_REF)) {
                builder.append(refTypeRef.getType().name());
                builder.append(" ");
            }
            appendTypeRef(builder, refTypeRef.getInnerTypeRef(), flags);
        }
        else if (typeRef instanceof CSharpEmptyGenericWrapperTypeRef wrapperTypeRef) {
            appendTypeRef(builder, wrapperTypeRef.getInnerTypeRef(), flags | NO_GENERIC_ARGUMENTS);
            builder.append("<>");
        }
        else if (typeRef instanceof CSharpTupleTypeRef tupleTypeRef) {
            PsiNameIdentifierOwner[] variables = tupleTypeRef.getVariables();
            DotNetTypeRef[] typeRefs = tupleTypeRef.getTypeRefs();

            builder.append("(");
            for (int i = 0; i < variables.length; i++) {
                PsiNameIdentifierOwner tuplePartVar = variables[i];
                DotNetTypeRef tuplePartTypeRef = typeRefs[i];

                if (i != 0) {
                    builder.append(", ");
                }

                appendTypeRef(builder, tuplePartTypeRef, flags);
                builder.append(" ");
                String name = tuplePartVar.getName();
                builder.append(name == null ? "Item" + (i + 1) : name);
            }
            builder.append(")");
        }
        else if (typeRef instanceof DotNetPointerTypeRef ptrTypeRef) {
            appendTypeRef(builder, ptrTypeRef.getInnerTypeRef(), flags);
            builder.append("*");
        }
        else {
            DotNetTypeResolveResult typeResolveResult = typeRef.resolve();
            DotNetGenericExtractor genericExtractor = typeResolveResult.getGenericExtractor();

            PsiElement element = typeResolveResult.getElement();

            if (BitUtil.isSet(flags, NULLABLE)) {
                if (element instanceof DotNetTypeDeclaration typeDecl) {
                    String vmQName = typeDecl.getVmQName();

                    if (DotNetTypes.System.Nullable$1.equals(vmQName)) {
                        DotNetGenericParameter[] genericParameters = typeDecl.getGenericParameters();

                        if (genericParameters.length > 0) {
                            DotNetGenericParameter firstParameter = genericParameters[0];

                            DotNetTypeRef firstTypeRef = genericExtractor.extract(firstParameter);

                            if (firstTypeRef != null) {
                                appendTypeRef(builder, firstTypeRef, flags);
                                builder.append("?");
                                return;
                            }
                        }
                    }
                }
            }

            if (element instanceof DotNetQualifiedElement qElem) {
                if (BitUtil.isSet(flags, ONLY_VM_QNAME)) {
                    if (qElem instanceof DotNetTypeDeclaration typeDecl) {
                        builder.append(typeDecl.getVmQName());
                    }
                    else {
                        builder.append(qElem.getPresentableQName());
                    }
                }
                else {
                    String qName = qElem.getPresentableQName();
                    String name = qElem.getName();

                    String typeAsKeyword = BitUtil.isSet(flags, FORCE_TYPE_KEYWORD)
                        || CSharpCodeGenerationStyle.of(typeRef.getProject()).get(CSharpCodeGenerationStyle.USE_LANGUAGE_DATA_TYPES)
                        ? ourTypesAsKeywords.get(qName)
                        : null;

                    if (BitUtil.isSet(flags, QUALIFIED_NAME)) {
                        if ((BitUtil.isSet(flags, TYPE_KEYWORD) || BitUtil.isSet(flags, FORCE_TYPE_KEYWORD)) && typeAsKeyword != null) {
                            builder.append(typeAsKeyword);
                        }
                        else if (qElem instanceof DotNetTypeDeclaration typeDeclaration
                            && hasOuterTypeArguments(typeDeclaration, genericExtractor)) {
                            // Class<Mammal>.Enum - the arguments of the outer generic type
                            appendOuterTypes(builder, typeDeclaration, genericExtractor, flags);
                            builder.append(name);
                        }
                        else {
                            builder.append(qName);
                        }
                    }
                    else {
                        if ((BitUtil.isSet(flags, TYPE_KEYWORD) || BitUtil.isSet(flags, FORCE_TYPE_KEYWORD)) && typeAsKeyword != null) {
                            builder.append(typeAsKeyword);
                        }
                        else {
                            builder.append(name);
                        }
                    }
                }
            }
            else if (element instanceof PsiNamedElement namedElem) {
                builder.append(namedElem.getName());
            }
            else {
                builder.append(BitUtil.isSet(flags, TYPE_KEYWORD) ? "object" : "Object");
            }

            if (!BitUtil.isSet(flags, NO_GENERIC_ARGUMENTS)) {
                if (element instanceof DotNetGenericParameterListOwner paramListOwner) {
                    DotNetGenericParameter[] genericParameters = paramListOwner.getGenericParameters();
                    if (genericParameters.length > 0) {
                        builder.append("<");
                        StubBlockUtil.join(
                            builder,
                            genericParameters,
                            (sb, v) -> {
                                DotNetTypeRef extractedTypeRef = genericExtractor.extract(v);
                                if (extractedTypeRef == null) {
                                    extractedTypeRef = new CSharpTypeRefFromGenericParameter(v);
                                }
                                appendTypeRef(sb, extractedTypeRef, flags);
                            },
                            ", "
                        );
                        builder.append(">");
                    }
                }
            }
        }
    }
}
