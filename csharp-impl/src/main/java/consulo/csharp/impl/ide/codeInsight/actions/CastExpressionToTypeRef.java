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

package consulo.csharp.impl.ide.codeInsight.actions;

import consulo.csharp.impl.localize.CSharpErrorLocalize;
import consulo.csharp.lang.impl.psi.CSharpFileFactory;
import consulo.csharp.lang.impl.psi.CSharpTypeRefPresentationUtil;
import consulo.dotnet.DotNetTypes;
import consulo.dotnet.psi.DotNetExpression;
import consulo.dotnet.psi.resolve.DotNetTypeRef;
import consulo.dotnet.psi.resolve.DotNetTypeRefUtil;
import consulo.language.editor.WriteCommandAction;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.psi.SmartPointerManager;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;

/**
 * @author VISTALL
 * @since 30.12.14
 */
public class CastExpressionToTypeRef implements LocalQuickFix {
    protected final SmartPsiElementPointer<DotNetExpression> myExpressionPointer;
    protected final DotNetTypeRef myExpectedTypeRef;

    public CastExpressionToTypeRef(DotNetExpression expression, DotNetTypeRef expectedTypeRef) {
        myExpressionPointer = SmartPointerManager.getInstance(expression.getProject()).createSmartPsiElementPointer(expression);
        myExpectedTypeRef = expectedTypeRef;
    }

    @Override
    @RequiredUIAccess
    public LocalizeValue getName() {
        DotNetExpression element = myExpressionPointer.getElement();
        if (element == null) {
            return LocalizeValue.empty();
        }
        return CSharpErrorLocalize.castTo0Fix(CSharpTypeRefPresentationUtil.buildTextWithKeyword(myExpectedTypeRef));
    }

    @Override
    @RequiredUIAccess
    public boolean isAvailable(ProblemDescriptor descriptor) {
        if (myExpectedTypeRef == DotNetTypeRef.UNKNOWN_TYPE) {
            return false;
        }
        DotNetExpression element = myExpressionPointer.getElement();
        if (element == null) {
            return false;
        }

        if (DotNetTypeRefUtil.isVmQNameEqual(myExpectedTypeRef, DotNetTypes.System.Void)) {
            return false;
        }
        return true;
    }

    @Override
    public boolean startInWriteAction() {
        return false;
    }

    @Override
    @RequiredUIAccess
    public void applyFix(Project project, ProblemDescriptor descriptor) {
        DotNetExpression element = myExpressionPointer.getElement();
        if (element == null) {
            return;
        }

        String typeText = CSharpTypeRefPresentationUtil.buildShortText(myExpectedTypeRef);

        DotNetExpression expression = CSharpFileFactory.createExpression(project, "(" + typeText + ") " + element.getText());

        WriteCommandAction.runWriteCommandAction(project, () -> {
            element.replace(expression);
        });
    }
}
