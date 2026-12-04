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
package consulo.csharp.lang.impl.psi.msil;

import consulo.annotation.access.RequiredReadAction;
import consulo.csharp.lang.impl.psi.CSharpElementVisitor;
import consulo.csharp.lang.impl.psi.CSharpTypeUtil;
import consulo.csharp.lang.impl.psi.DotNetTypes2;
import consulo.csharp.lang.impl.psi.source.resolve.type.CSharpRefTypeRef;
import consulo.csharp.lang.impl.psi.source.resolve.type.CSharpTypeRefByQName;
import consulo.csharp.lang.psi.CSharpModifier;
import consulo.dotnet.DotNetTypes;
import consulo.dotnet.externalAttributes.*;
import consulo.dotnet.psi.*;
import consulo.dotnet.psi.impl.externalAttributes.nodes.ExternalAttributeNodeImpl;
import consulo.dotnet.psi.resolve.DotNetRefTypeRef;
import consulo.dotnet.psi.resolve.DotNetTypeRef;
import consulo.dotnet.util.ArrayUtil2;
import consulo.language.psi.PsiElement;
import consulo.msil.impl.lang.psi.MsilTokens;
import consulo.msil.impl.lang.psi.impl.MsilTypeByRefImpl;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * @author VISTALL
 * @since 2014-05-23
 */
public class MsilParameterAsCSharpParameter extends MsilVariableAsCSharpVariable implements DotNetParameter {
    private final DotNetLikeMethodDeclaration myMethodDeclaration;
    private final int myIndex;

    @RequiredReadAction
    public MsilParameterAsCSharpParameter(
        PsiElement parent,
        DotNetVariable variable,
        DotNetLikeMethodDeclaration methodDeclaration,
        int index
    ) {
        super(parent, getAdditionalModifiers(index, methodDeclaration, variable), variable);
        myMethodDeclaration = methodDeclaration;
        myIndex = index;
    }

    @RequiredReadAction
    private static CSharpModifier[] getAdditionalModifiers(int index, DotNetLikeMethodDeclaration parent, DotNetVariable variable) {
        if (index == 0) {
            PsiElement msilElement = parent.getOriginalElement();
            // we can use mirror due ExtensionAttribute is in ban list
            if (DotNetAttributeUtil.hasAttribute(msilElement, DotNetTypes.System.Runtime.CompilerServices.ExtensionAttribute)) {
                return new CSharpModifier[]{CSharpModifier.THIS};
            }
        }

        DotNetModifierList modifierList = variable.getModifierList();
        if (modifierList != null && variable.getType() instanceof MsilTypeByRefImpl) {
            if (modifierList.hasModifier(MsilTokens.BRACKET_OUT_KEYWORD)) {
                return new CSharpModifier[]{CSharpModifier.OUT};
            }
            if (MsilTypeAttributeDecoder.isReadOnlyReference(modifierList.getAttributes())) {
                return new CSharpModifier[]{CSharpModifier.IN};
            }
        }
        return CSharpModifier.EMPTY_ARRAY;
    }

    @RequiredReadAction
    @Override
    protected MsilModifierListToCSharpModifierList createModifierList(CSharpModifier[] modifiers, DotNetVariable variable) {
        return new MsilModifierListToCSharpModifierList(modifiers, variable, variable.getModifierList()) {
            @Override
            @RequiredReadAction
            public List<ExternalAttributeNode> findAttributes(ExternalAttributeHolder holder) {
                PsiElement parent = myMethodDeclaration.getParent();
                if (!(parent instanceof DotNetTypeDeclaration typeDecl)) {
                    return Collections.emptyList();
                }

                String vmQName = Objects.requireNonNull(typeDecl.getVmQName());

                List<ExternalAttributeNode> attributesFromExternal = getAttributesFromExternal(holder, vmQName);
                if (DotNetTypes2.System.Diagnostics.DebuggerDisplayAttribute.equals(vmQName) && getIndex() == 0) {
                    ExternalAttributeNodeImpl externalAttributeNode =
                        new ExternalAttributeNodeImpl("MustBe.Consulo.Attributes.InjectLanguageAttribute");
                    externalAttributeNode.addArgument(new ExternalAttributeArgumentNode(DotNetTypes.System.String, "CFS:C#_EXPRESSION"));
                    if (attributesFromExternal.isEmpty()) {
                        return List.of(externalAttributeNode);
                    }
                    else {
                        List<ExternalAttributeNode> list = new ArrayList<>(attributesFromExternal);
                        list.add(externalAttributeNode);
                        return list;
                    }
                }
                return attributesFromExternal;
            }

            @RequiredReadAction
            private List<ExternalAttributeNode> getAttributesFromExternal(ExternalAttributeHolder holder, String vmQName) {
                ExternalAttributeWithChildrenNode classNode = holder.findClassNode(vmQName);
                if (classNode == null) {
                    return Collections.emptyList();
                }

                DotNetTypeRef[] parameterTypeRefs = myMethodDeclaration.getParameterTypeRefs();

                ExternalAttributeWithChildrenNode correctExternalMethod = null;
                topLoop:
                for (ExternalAttributeSimpleNode simpleNode : classNode.getChildren()) {
                    if (!(simpleNode instanceof ExternalAttributeWithChildrenNode methodNode)) {
                        continue;
                    }

                    if (!Objects.equals(methodNode.getName(), myMethodDeclaration.getName())) {
                        continue;
                    }

                    List<ExternalAttributeSimpleNode> children = methodNode.getChildren();

                    if (parameterTypeRefs.length != children.size()) {
                        continue;
                    }

                    for (int i = 0; i < parameterTypeRefs.length; i++) {
                        DotNetTypeRef parameterTypeRef = parameterTypeRefs[i];
                        ExternalAttributeSimpleNode externalAttributeSimpleNode = children.get(i);
                        if (!CSharpTypeUtil.isTypeEqual(
                            parameterTypeRef,
                            new CSharpTypeRefByQName(
                                myMethodDeclaration.getProject(),
                                myMethodDeclaration.getResolveScope(),
                                externalAttributeSimpleNode.getName()
                            )
                        )) {
                            continue topLoop;
                        }
                    }
                    correctExternalMethod = methodNode;
                    break;
                }

                if (correctExternalMethod == null) {
                    return Collections.emptyList();
                }

                List<ExternalAttributeSimpleNode> children = correctExternalMethod.getChildren();
                ExternalAttributeSimpleNode parameterNode = ArrayUtil2.safeGet(children, myIndex);
                return parameterNode == null ? Collections.emptyList() : parameterNode.getAttributes();
            }
        };
    }

    @Override
    @RequiredReadAction
    public DotNetTypeRef toTypeRefImpl() {
        DotNetTypeRef typeRef = super.toTypeRefImpl();
        // an in parameter is passed by reference - but has the type of the value, as in C#
        if (hasModifier(CSharpModifier.IN) && typeRef instanceof DotNetRefTypeRef refTypeRef) {
            return refTypeRef.getInnerTypeRef();
        }
        // check to ref not needed - it default wrapping to ref
        if (hasModifier(CSharpModifier.OUT)) {
            if (!(typeRef instanceof DotNetRefTypeRef refTypeRef)) {
                return typeRef;
            }

            return new CSharpRefTypeRef(
                getProject(),
                getResolveScope(),
                CSharpRefTypeRef.Type.out,
                refTypeRef.getInnerTypeRef()
            );
        }
        return typeRef;
    }

    @Override
    @RequiredReadAction
    public String getName() {
        String name = super.getName();
        return name == null ? "p" + myIndex : name;
    }

    @Nullable
    @Override
    public DotNetParameterListOwner getOwner() {
        return myMethodDeclaration;
    }

    @Override
    public int getIndex() {
        return myIndex;
    }

    @Override
    public void accept(CSharpElementVisitor visitor) {
        visitor.visitParameter(this);
    }
}
