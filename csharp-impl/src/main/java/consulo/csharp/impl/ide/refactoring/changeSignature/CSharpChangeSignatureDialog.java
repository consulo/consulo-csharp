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
package consulo.csharp.impl.ide.refactoring.changeSignature;

import consulo.annotation.access.RequiredReadAction;
import consulo.csharp.impl.ide.highlight.check.impl.CS1547;
import consulo.csharp.impl.ide.refactoring.util.CSharpNameSuggesterUtil;
import consulo.csharp.lang.CSharpFileType;
import consulo.csharp.lang.impl.psi.CSharpTypeRefPresentationUtil;
import consulo.csharp.lang.impl.psi.fragment.CSharpFragmentFactory;
import consulo.csharp.lang.impl.psi.fragment.CSharpFragmentFileImpl;
import consulo.csharp.lang.impl.psi.source.resolve.type.CSharpTypeRefByQName;
import consulo.csharp.lang.psi.CSharpAccessModifier;
import consulo.csharp.lang.psi.CSharpMethodDeclaration;
import consulo.csharp.lang.psi.CSharpModifier;
import consulo.dotnet.DotNetTypes;
import consulo.dotnet.psi.DotNetExpression;
import consulo.dotnet.psi.DotNetLikeMethodDeclaration;
import consulo.dotnet.psi.DotNetParameter;
import consulo.dotnet.psi.DotNetType;
import consulo.dotnet.psi.resolve.DotNetTypeRef;
import consulo.internal.dotnet.msil.decompiler.textBuilder.util.StubBlockUtil;
import consulo.language.editor.refactoring.BaseRefactoringProcessor;
import consulo.language.editor.refactoring.changeSignature.CallerChooserBase;
import consulo.language.editor.refactoring.changeSignature.ChangeSignatureDialogBase;
import consulo.language.editor.refactoring.changeSignature.ChangeSignatureProcessorBase;
import consulo.language.editor.refactoring.changeSignature.FormParameterRowEditor;
import consulo.language.editor.refactoring.changeSignature.MethodDescriptor;
import consulo.language.editor.refactoring.changeSignature.MethodNodeBase;
import consulo.language.editor.refactoring.changeSignature.ParameterRowEditor;
import consulo.language.editor.refactoring.localize.RefactoringLocalize;
import consulo.language.editor.refactoring.ui.ComboBoxVisibilityPanel;
import consulo.language.editor.ui.EditorBox;
import consulo.language.editor.ui.VisibilityPanelBase;
import consulo.language.file.LanguageFileType;
import consulo.language.psi.PsiCodeFragment;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.ComboBox;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.usage.UsageInfo;
import consulo.usage.UsageViewDescriptor;
import consulo.util.lang.Comparing;
import consulo.util.lang.StringUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * @author VISTALL
 * @since 2014-05-20
 */
public class CSharpChangeSignatureDialog extends ChangeSignatureDialogBase<
    CSharpParameterInfo,
    DotNetLikeMethodDeclaration,
    CSharpAccessModifier,
    CSharpMethodDescriptor,
    CSharpParameterTableModelItem
    > {

    public CSharpChangeSignatureDialog(
        Project project,
        CSharpMethodDescriptor method,
        boolean allowDelegation,
        PsiElement defaultValueContext
    ) {
        super(project, method, allowDelegation, defaultValueContext);
    }

    @Override
    protected LanguageFileType getFileType() {
        return CSharpFileType.INSTANCE;
    }

    @Override
    protected CSharpParameterTableModelItem createItem(@Nullable CSharpParameterInfo parameter) {
        CSharpParameterInfo info = parameter;
        if (info == null) {
            info = new CSharpParameterInfo(
                "",
                null,
                new CSharpTypeRefByQName(myDefaultValueContext, DotNetTypes.System.Object),
                getItems().size()
            );
        }
        PsiCodeFragment typeFragment = CSharpFragmentFactory.createTypeFragment(myProject, info.getTypeText(), myDefaultValueContext);
        PsiCodeFragment defaultValueFragment = CSharpFragmentFactory.createExpressionFragment(myProject, "", myDefaultValueContext);
        return new CSharpParameterTableModelItem(info, typeFragment, defaultValueFragment);
    }

    @Override
    @RequiredUIAccess
    protected BaseRefactoringProcessor createRefactoringProcessor() {
        CSharpChangeInfo changeInfo = generateChangeInfo(getFragmentText(myReturnTypeCodeFragment));

        return new ChangeSignatureProcessorBase(getProject(), changeInfo) {
            @Override
            protected UsageViewDescriptor createUsageViewDescriptor(UsageInfo[] usages) {
                return new ChangeSignatureViewDescriptor(myMethod.getMethod());
            }
        };
    }

    @Override
    @RequiredUIAccess
    protected ParameterRowEditor createRowEditor(CSharpParameterTableModelItem item) {
        FormParameterRowEditor editor = new FormParameterRowEditor(myProject);

        ComboBox.Builder<String> modifierBuilder = ComboBox.builder();
        modifierBuilder.add("", LocalizeValue.empty());
        for (CSharpModifier modifier : CSharpParameterInfo.ourParameterModifiers) {
            modifierBuilder.add(modifier.getPresentableText(), LocalizeValue.of(modifier.getPresentableText()));
        }
        ComboBox<String> modifierComboBox = modifierBuilder.build();
        CSharpModifier currentModifier = item.parameter.getModifier();
        modifierComboBox.setValue(currentModifier == null ? "" : currentModifier.getPresentableText());
        modifierComboBox.addValueListener(event -> editor.fireChanged());
        editor.add(LocalizeValue.localizeTODO("Modifier:"), modifierComboBox);
        editor.addCommitter(() -> item.parameter.setModifier(findParameterModifier(modifierComboBox.getValue())));

        EditorBox typeBox = editor.addCodeFragment(RefactoringLocalize.columnNameType(), item.typeCodeFragment, getFileType());
        editor.addCommitter(() -> item.parameter.setTypeText(getFragmentText(item.typeCodeFragment)));
        editor.setPreferredFocusedComponent(typeBox);

        editor.addText(RefactoringLocalize.columnNameName(), item.parameter.getName(), getFileType(), item.parameter::setName);

        if (item.parameter.getOldIndex() == -1) {
            editor.nextRow();
            editor.addCodeFragment(LocalizeValue.localizeTODO("Argument value:"), item.defaultValueCodeFragment, getFileType());
        }
        return editor;
    }

    private static @Nullable CSharpModifier findParameterModifier(@Nullable String text) {
        for (CSharpModifier modifier : CSharpParameterInfo.ourParameterModifiers) {
            if (modifier.getPresentableText().equals(text)) {
                return modifier;
            }
        }
        return null;
    }

    @Override
    protected boolean mayPropagateParameters() {
        return false;
    }

    @Override
    protected boolean isEmptyRow(CSharpParameterTableModelItem item) {
        if (!StringUtil.isEmpty(item.parameter.getName())) {
            return false;
        }
        if (!StringUtil.isEmpty(item.parameter.getTypeText())) {
            return false;
        }
        return true;
    }

    @Override
    @RequiredUIAccess
    protected LocalizeValue getRowPresentation(CSharpParameterTableModelItem item) {
        StringBuilder text = new StringBuilder();
        CSharpModifier modifier = item.parameter.getModifier();
        if (modifier != null) {
            text.append(modifier.getPresentableText()).append(" ");
        }
        text.append(getFragmentText(item.typeCodeFragment)).append(" ").append(item.parameter.getName());

        String defaultValue = getFragmentText(item.defaultValueCodeFragment);
        if (defaultValue.isEmpty()) {
            return LocalizeValue.of(text.toString());
        }
        return LocalizeValue.join(
            LocalizeValue.of(text.toString()),
            LocalizeValue.localizeTODO(" // argument value = "),
            LocalizeValue.of(defaultValue)
        );
    }

    public DotNetLikeMethodDeclaration getMethodDeclaration() {
        return myMethod.getMethod();
    }

    @RequiredReadAction
    private CSharpChangeInfo generateChangeInfo(String returnTypeText) {
        DotNetLikeMethodDeclaration methodDeclaration = getMethodDeclaration();
        String newName = null;
        if (myMethod.canChangeName()) {
            String methodName = getMethodName();
            if (!Comparing.equal(methodName, methodDeclaration.getName())) {
                newName = methodName;
            }
        }

        String newReturnType = null;
        if (myMethod.canChangeReturnType() == MethodDescriptor.ReadWriteOption.ReadWrite) {
            if (!Comparing.equal(typeText(methodDeclaration.getReturnTypeRef()), returnTypeText)) {
                newReturnType = returnTypeText;
            }
        }

        CSharpAccessModifier newVisibility = null;
        if (myMethod.canChangeVisibility()) {
            CSharpAccessModifier visibility = getVisibility();
            if (myMethod.getVisibility() != visibility) {
                newVisibility = visibility;
            }
        }

        boolean parametersChanged = false;
        List<CSharpParameterInfo> parameters = getParameters();
        DotNetParameter[] psiParameters = methodDeclaration.getParameters();
        if (parameters.size() != psiParameters.length) {
            parametersChanged = true;
        }
        else {
            for (int i = 0; i < parameters.size(); i++) {
                DotNetParameter psiParameter = psiParameters[i];
                CSharpParameterInfo newParameter = parameters.get(i);
                if (!Comparing.equal(newParameter.getName(), psiParameter.getName())) {
                    parametersChanged = true;
                    break;
                }
                if (!Comparing.equal(newParameter.getTypeText(), typeText(psiParameter.toTypeRef(false)))) {
                    parametersChanged = true;
                    break;
                }
                if (!Comparing.equal(newParameter.getModifier(), CSharpParameterInfo.findModifier(psiParameter))) {
                    parametersChanged = true;
                    break;
                }
            }
        }
        return new CSharpChangeInfo(methodDeclaration, parameters, parametersChanged, newName, newReturnType, newVisibility);
    }

    @RequiredReadAction
    private String typeText(DotNetTypeRef typeRef) {
        return CSharpTypeRefPresentationUtil.buildShortText(typeRef);
    }

    @Override
    @RequiredReadAction
    public List<CSharpParameterInfo> getParameters() {
        List<CSharpParameterTableModelItem> items = getItems();
        List<CSharpParameterInfo> result = new ArrayList<>(items.size());
        int i = 0;
        for (CSharpParameterTableModelItem item : items) {
            DotNetParameter parameter = item.parameter.getParameter();
            DotNetTypeRef typeRef = parameter == null
                ? new CSharpTypeRefByQName(myDefaultValueContext, DotNetTypes.System.Object)
                : parameter.toTypeRef(true);

            CSharpParameterInfo info = new CSharpParameterInfo(item.parameter.getName(), parameter, typeRef, i++);

            DotNetType type = PsiTreeUtil.getChildOfType(item.typeCodeFragment, DotNetType.class);
            info.setTypeText(type == null ? "" : type.getText());
            info.setModifier(item.parameter.getModifier());
            info.setTypeRef(type == null ? null : type.toTypeRef());

            DotNetExpression expression = PsiTreeUtil.getChildOfType(item.defaultValueCodeFragment, DotNetExpression.class);
            info.setDefaultValue(expression == null ? "" : expression.getText());

            result.add(info);
        }
        return result;
    }

    @Override
    protected PsiCodeFragment createReturnTypeCodeFragment() {
        String text = CSharpTypeRefPresentationUtil.buildShortText(myMethod.getMethod().getReturnTypeRef());
        CSharpFragmentFileImpl typeFragment = CSharpFragmentFactory.createTypeFragment(getProject(), text, myDefaultValueContext);
        typeFragment.putUserData(CS1547.ourReturnTypeFlag, Boolean.TRUE);
        return typeFragment;
    }

    @Override
    protected @Nullable CallerChooserBase<DotNetLikeMethodDeclaration> createCallerChooser(
        LocalizeValue title,
        @Nullable MethodNodeBase<DotNetLikeMethodDeclaration> previousRoot,
        Consumer<Set<DotNetLikeMethodDeclaration>> callback
    ) {
        return null;
    }

    @Override
    @RequiredUIAccess
    protected @Nullable LocalizeValue validateAndCommitData() {
        String methodName = getMethodName();
        if (StringUtil.isEmpty(methodName) || CSharpNameSuggesterUtil.isKeyword(methodName)) {
            return LocalizeValue.localizeTODO("Bad method name");
        }

        for (CSharpParameterInfo parameterInfo : getParameters()) {
            String name = parameterInfo.getName();
            if (StringUtil.isEmpty(name) || CSharpNameSuggesterUtil.isKeyword(name)) {
                return LocalizeValue.localizeTODO("Bad parameter name");
            }

            if (parameterInfo.getTypeRef() == null) {
                return LocalizeValue.localizeTODO("Parameter '" + name + "' have bad type");
            }
        }
        return null;
    }

    @Override
    @RequiredReadAction
    protected String calculateSignature() {
        DotNetLikeMethodDeclaration methodDeclaration = getMethodDeclaration();
        PsiCodeFragment returnTypeFragment = myReturnTypeCodeFragment;
        CSharpChangeInfo sharpChangeInfo = generateChangeInfo(returnTypeFragment == null ? "" : returnTypeFragment.getText().trim());
        CSharpAccessModifier newVisibility = sharpChangeInfo.getNewVisibility();
        StringBuilder builder = new StringBuilder();
        if (newVisibility != null) {
            builder.append(newVisibility.getPresentableText()).append(" ");
        }
        else {
            builder.append(myMethod.getVisibility().getPresentableText()).append(" ");
        }

        if (methodDeclaration instanceof CSharpMethodDeclaration) {
            if (sharpChangeInfo.isReturnTypeChanged()) {
                builder.append(sharpChangeInfo.getNewReturnType()).append(" ");
            }
            else {
                builder.append(typeText(methodDeclaration.getReturnTypeRef())).append(" ");
            }
        }

        if (sharpChangeInfo.isNameChanged()) {
            builder.append(sharpChangeInfo.getNewName());
        }
        else {
            builder.append(methodDeclaration.getName());
        }
        builder.append("(");
        StubBlockUtil.join(
            builder,
            sharpChangeInfo.getNewParameters(),
            (b, parameterInfo) -> {
                CSharpModifier modifier = parameterInfo.getModifier();
                if (modifier != null) {
                    b.append(modifier.getPresentableText()).append(" ");
                }
                b.append(parameterInfo.getTypeText());
                b.append(" ");
                b.append(parameterInfo.getName());
            },
            ", "
        );

        builder.append(");");

        return builder.toString();
    }

    @Override
    @RequiredUIAccess
    protected VisibilityPanelBase<CSharpAccessModifier> createVisibilityControl() {
        CSharpAccessModifier[] values = CSharpAccessModifier.VALUES;
        LocalizeValue[] names = new LocalizeValue[values.length];
        for (int i = 0; i < values.length; i++) {
            names[i] = LocalizeValue.of(values[i].getPresentableText());
        }
        return new ComboBoxVisibilityPanel<>(values, names);
    }
}
