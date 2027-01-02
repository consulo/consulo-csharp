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

import consulo.annotation.access.RequiredWriteAction;
import consulo.csharp.lang.impl.psi.CSharpTokenSets;
import consulo.dotnet.psi.DotNetExpression;
import consulo.dotnet.psi.DotNetParameter;
import consulo.dotnet.psi.DotNetVariable;
import consulo.language.ast.ASTNode;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.SmartPointerManager;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.localize.LocalizeValue;
import consulo.project.Project;


/**
 * @author VISTALL
 * @since 24.05.2015
 */
public class RemoveVariableInitializer implements LocalQuickFix {
    private LocalizeValue myText = LocalizeValue.empty();

    @Override
    public LocalizeValue getName() {
        return myText;
    }

  private SmartPsiElementPointer<DotNetVariable> myPointer;

  public RemoveVariableInitializer(DotNetVariable variable) {
    myPointer = SmartPointerManager.getInstance(variable.getProject()).createSmartPsiElementPointer(variable);
    myText = variable instanceof DotNetParameter ? LocalizeValue.localizeTODO("Remove initializer") : LocalizeValue.localizeTODO("Remove default value");
  }

  @Override
  public boolean isAvailable(ProblemDescriptor descriptor) {
    DotNetVariable element = myPointer.getElement();
    return element != null && element.getInitializer() != null;
  }

  @Override
  @RequiredWriteAction
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    DotNetVariable element = myPointer.getElement();
    if (element == null) {
      return;
    }
    PsiDocumentManager.getInstance(project).commitAllDocuments();

    DotNetExpression initializer = element.getInitializer();
    if (initializer == null) {
      return;
    }

    initializer.delete();

    ASTNode node = element.getNode();
    ASTNode childByType = node.findChildByType(CSharpTokenSets.EQ);
    if (childByType != null) {
      node.removeChild(childByType);
    }
  }
}
