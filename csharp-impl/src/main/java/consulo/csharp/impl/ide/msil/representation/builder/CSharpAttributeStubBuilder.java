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
package consulo.csharp.impl.ide.msil.representation.builder;

import consulo.annotation.access.RequiredReadAction;
import consulo.csharp.lang.impl.psi.source.resolve.type.CSharpArrayTypeRef;
import consulo.csharp.lang.impl.psi.source.resolve.type.CSharpEmptyGenericWrapperTypeRef;
import consulo.csharp.lang.impl.psi.source.resolve.type.CSharpGenericWrapperTypeRef;
import consulo.csharp.lang.impl.psi.source.resolve.type.CSharpTypeRefByQName;
import consulo.dotnet.DotNetTypes;
import consulo.dotnet.psi.resolve.DotNetTypeRef;
import consulo.internal.dotnet.asm.signature.*;
import consulo.internal.dotnet.msil.decompiler.textBuilder.util.StubBlockUtil;
import consulo.internal.dotnet.msil.decompiler.util.MsilHelper;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.logging.Logger;
import consulo.msil.impl.lang.stubbing.MsilCustomAttributeArgumentList;
import consulo.msil.impl.lang.stubbing.MsilCustomAttributeStubber;
import consulo.msil.impl.lang.stubbing.values.MsiCustomAttributeValue;
import consulo.msil.impl.lang.stubbing.values.MsilCustomAttributeEnumValue;
import consulo.msil.lang.psi.MsilCustomAttribute;
import consulo.project.Project;
import consulo.util.lang.StringUtil;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * @author VISTALL
 * @since 2014-03-21
 */
public class CSharpAttributeStubBuilder {
    private static final Logger LOGGER = Logger.getInstance(CSharpAttributeStubBuilder.class);

    @RequiredReadAction
    public static void append(StringBuilder builder, MsilCustomAttribute attribute) {
        MsilCustomAttributeArgumentList attributeArgumentList = MsilCustomAttributeStubber.build(attribute);

        List<MsiCustomAttributeValue> constructorArguments = attributeArgumentList.getConstructorArguments();
        Map<String, MsiCustomAttributeValue> namedArguments = attributeArgumentList.getNamedArguments();
        if (constructorArguments.isEmpty() && namedArguments.isEmpty()) {
            return;
        }

        builder.append("(");
        for (int i = 0; i < constructorArguments.size(); i++) {
            if (i != 0) {
                builder.append(", ");
            }

            appendValue(builder, constructorArguments.get(i), attribute.getProject(), attribute.getResolveScope());
        }

        if (!constructorArguments.isEmpty() && !namedArguments.isEmpty()) {
            builder.append(", ");
        }

        boolean first = false;
        for (Map.Entry<String, MsiCustomAttributeValue> entry : namedArguments.entrySet()) {
            if (!first) {
                first = true;
            }
            else {
                builder.append(", ");
            }

            builder.append(entry.getKey()).append(" = ");
            appendValue(builder, entry.getValue(), attribute.getProject(), attribute.getResolveScope());
        }
        builder.append(")");
    }

    @RequiredReadAction
    private static void appendValue(StringBuilder builder, MsiCustomAttributeValue value, Project project, GlobalSearchScope scope) {
        if (value instanceof MsilCustomAttributeEnumValue attrEnumVal) {
            DotNetTypeRef typeRef = toTypeRef(project, scope, value.getTypeSignature(), true);

            assert typeRef != null;

            List<String> values = attrEnumVal.getValues();

            StubBlockUtil.join(
                builder,
                values,
                (sb, s) -> {
                    CSharpStubBuilderVisitor.appendTypeRef(project, sb, typeRef);
                    sb.append(".").append(s);
                },
                " | "
            );
        }
        else {
            Object realValue = value.getValue();
            if (realValue instanceof CharSequence cs) {
                builder.append("\"");
                builder.append(cs);
                builder.append("\"");
            }
            else if (realValue instanceof TypeSignature typeSignature) {
                DotNetTypeRef typeRef = toTypeRef(project, scope, typeSignature, true);
                assert typeRef != null;
                builder.append("typeof(");
                CSharpStubBuilderVisitor.appendTypeRef(project, builder, typeRef);
                builder.append(")");
            }
            else {
                builder.append(realValue);
            }
        }
    }

    @Nullable
    @RequiredReadAction
    private static DotNetTypeRef toTypeRef(Project project, GlobalSearchScope scope, TypeSignature typeSignature, boolean firstEnter) {
        if (typeSignature == null) {
            return null;
        }
        if (typeSignature == TypeSignature.BOOLEAN) {
            return new CSharpTypeRefByQName(project, scope, DotNetTypes.System.Boolean);
        }
        else if (typeSignature == TypeSignature.STRING) {
            return new CSharpTypeRefByQName(project, scope, DotNetTypes.System.String);
        }
        else if (typeSignature == TypeSignature.U1) {
            return new CSharpTypeRefByQName(project, scope, DotNetTypes.System.Byte);
        }
        else if (typeSignature == TypeSignature.I1) {
            return new CSharpTypeRefByQName(project, scope, DotNetTypes.System.SByte);
        }
        if (typeSignature == TypeSignature.U2) {
            return new CSharpTypeRefByQName(project, scope, DotNetTypes.System.UInt16);
        }
        else if (typeSignature == TypeSignature.I2) {
            return new CSharpTypeRefByQName(project, scope, DotNetTypes.System.Int16);
        }
        else if (typeSignature == TypeSignature.U4) {
            return new CSharpTypeRefByQName(project, scope, DotNetTypes.System.UInt32);
        }
        else if (typeSignature == TypeSignature.I4) {
            return new CSharpTypeRefByQName(project, scope, DotNetTypes.System.Int32);
        }
        else if (typeSignature == TypeSignature.U8) {
            return new CSharpTypeRefByQName(project, scope, DotNetTypes.System.UInt64);
        }
        else if (typeSignature == TypeSignature.I8) {
            return new CSharpTypeRefByQName(project, scope, DotNetTypes.System.Int64);
        }
        else if (typeSignature == TypeSignature.R4) {
            return new CSharpTypeRefByQName(project, scope, DotNetTypes.System.Single);
        }
        else if (typeSignature == TypeSignature.R8) {
            return new CSharpTypeRefByQName(project, scope, DotNetTypes.System.Double);
        }
        else if (typeSignature == TypeSignature.CHAR) {
            return new CSharpTypeRefByQName(project, scope, DotNetTypes.System.Char);
        }
        else if (typeSignature instanceof TypeSignatureWithGenericParameters typeSignatureWithGenericParameters) {
            List<TypeSignature> genericArguments = typeSignatureWithGenericParameters.getGenericArguments();
            DotNetTypeRef[] innerTypeRefs = new DotNetTypeRef[genericArguments.size()];
            for (int i = 0; i < innerTypeRefs.length; i++) {
                innerTypeRefs[i] = toTypeRef(project, scope, genericArguments.get(i), false);
            }
            return new CSharpGenericWrapperTypeRef(
                project,
                scope,
                toTypeRef(project, scope, typeSignatureWithGenericParameters.getSignature(), false),
                innerTypeRefs
            );
        }
        else if (typeSignature instanceof ArrayTypeSignature arrayTypeSignature) {
            ArrayShapeSignature arrayShape = arrayTypeSignature.getArrayShape();
            return new CSharpArrayTypeRef(
                project,
                scope,
                toTypeRef(project, scope, arrayTypeSignature.getElementType(), false),
                arrayShape.getRank()
            );
        }
        else if (typeSignature instanceof ValueTypeSignature valueTypeSignature) {
            return new CSharpTypeRefByQName(project, scope, valueTypeSignature.getValueType().getFullName());
        }
        else if (typeSignature instanceof ClassTypeSignature classTypeSignature) {
            String fullName = classTypeSignature.getClassType().getFullName();
            CSharpTypeRefByQName innerTypeRef = new CSharpTypeRefByQName(project, scope, fullName);
            if (firstEnter) {
                if (StringUtil.containsChar(fullName, MsilHelper.GENERIC_MARKER_IN_NAME)) {
                    return new CSharpEmptyGenericWrapperTypeRef(innerTypeRef);
                }
            }
            return innerTypeRef;
        }
        else {
            LOGGER.error("Unknown how convert: " + typeSignature.toString() + ":0x" + Integer.toHexString(typeSignature.getType()));
            return new CSharpTypeRefByQName(project, scope, DotNetTypes.System.Object);
        }
    }
}
