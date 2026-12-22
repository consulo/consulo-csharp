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
package consulo.csharp.impl.ide.refactoring.extractMethod;

import consulo.csharp.impl.ide.refactoring.changeSignature.CSharpChangeSignatureDialog;
import consulo.csharp.impl.ide.refactoring.changeSignature.CSharpMethodDescriptor;
import consulo.csharp.impl.ide.refactoring.changeSignature.CSharpParameterInfo;
import consulo.csharp.lang.impl.psi.light.builder.CSharpLightMethodDeclarationBuilder;
import consulo.csharp.lang.impl.psi.light.builder.CSharpLightParameterBuilder;
import consulo.csharp.lang.impl.psi.source.resolve.type.CSharpTypeRefByQName;
import consulo.csharp.lang.psi.CSharpAccessModifier;
import consulo.csharp.lang.psi.CSharpModifier;
import consulo.dotnet.DotNetTypes;
import consulo.dotnet.psi.DotNetLikeMethodDeclaration;
import consulo.dotnet.psi.DotNetType;
import consulo.dotnet.psi.resolve.DotNetTypeRef;
import consulo.language.editor.refactoring.BaseRefactoringProcessor;
import consulo.language.editor.refactoring.localize.RefactoringLocalize;
import consulo.language.editor.ui.EditorBox;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.platform.base.localize.CommonLocalize;
import consulo.project.Project;
import consulo.ui.Component;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.dialog.action.DialogOkAction;
import consulo.util.lang.StringUtil;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

/**
 * @author VISTALL
 * @since 2015-11-07
 */
public class CSharpExtractMethodDialog extends CSharpChangeSignatureDialog {
    private final Predicate<DotNetLikeMethodDeclaration> myProcessor;

    public CSharpExtractMethodDialog(
        Project project,
        CSharpMethodDescriptor method,
        boolean allowDelegation,
        PsiElement defaultValueContext,
        @RequiredUIAccess Predicate<DotNetLikeMethodDeclaration> processor
    ) {
        super(project, method, allowDelegation, defaultValueContext);
        myProcessor = processor;
    }

    @Override
    public LocalizeValue getTitle() {
        return RefactoringLocalize.extractMethodTitle();
    }

    @Override
    protected DialogOkAction createOkAction() {
        return new DialogOkAction(CommonLocalize.buttonOk());
    }

    @Override
    @RequiredUIAccess
    protected Component createNorthComponent() {
        Component component = super.createNorthComponent();
        EditorBox nameBox = myNameBox;
        if (nameBox != null) {
            nameBox.addValueListener(event -> validateButtons());
        }
        return component;
    }

    @Override
    @RequiredUIAccess
    protected void invokeRefactoring(BaseRefactoringProcessor processor) {
        CSharpLightMethodDeclarationBuilder builder = new CSharpLightMethodDeclarationBuilder(getProject());
        builder.withName(getMethodName());
        CSharpAccessModifier visibility = getVisibility();
        if (visibility != null) {
            for (CSharpModifier modifier : visibility.getModifiers()) {
                builder.addModifier(modifier);
            }
        }

        if (myMethod.getMethod().hasModifier(CSharpModifier.STATIC)) {
            builder.addModifier(CSharpModifier.STATIC);
        }

        DotNetTypeRef returnTypeRef = new CSharpTypeRefByQName(myMethod.getMethod(), DotNetTypes.System.Void);
        DotNetType returnType = PsiTreeUtil.getChildOfType(myReturnTypeCodeFragment, DotNetType.class);
        if (returnType != null) {
            returnTypeRef = returnType.toTypeRef();
        }

        builder.withReturnType(returnTypeRef);

        List<CSharpParameterInfo> parameters = getParameters();
        for (CSharpParameterInfo parameter : parameters) {
            CSharpLightParameterBuilder parameterBuilder = new CSharpLightParameterBuilder(getProject());
            parameterBuilder.withName(parameter.getName());
            parameterBuilder.withTypeRef(parameter.getTypeRef());
            CSharpModifier modifier = parameter.getModifier();
            if (modifier != null) {
                parameterBuilder.addModifier(modifier);
            }

            builder.addParameter(parameterBuilder);
        }

        myProcessor.test(builder);

        closeOKAction();
    }

    @Override
    protected boolean hasPreviewButton() {
        return false;
    }

    @Override
    protected boolean areButtonsValid() {
        return !StringUtil.isEmpty(getMethodName());
    }

    @Override
    @RequiredUIAccess
    protected @Nullable BaseRefactoringProcessor createRefactoringProcessor() {
        return null;
    }

    @Override
    @RequiredUIAccess
    public @Nullable Component getPreferredFocusedComponent() {
        return myNameBox;
    }
}
