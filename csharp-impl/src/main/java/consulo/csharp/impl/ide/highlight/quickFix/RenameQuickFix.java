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

package consulo.csharp.impl.ide.highlight.quickFix;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.psi.PsiNamedElement;
import consulo.language.psi.SmartPointerManager;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.localize.LocalizeValue;
import consulo.project.Project;


/**
 * @author VISTALL
 * @since 12.11.14
 */
public class RenameQuickFix implements LocalQuickFix {
    private LocalizeValue myText = LocalizeValue.empty();

    @Override
    public LocalizeValue getName() {
        return myText;
    }

  private final String myNewName;
  private final SmartPsiElementPointer<PsiNamedElement> myPointer;

  @RequiredReadAction
  public RenameQuickFix(String newName, PsiNamedElement namedElement) {
    myNewName = newName;
    myPointer = SmartPointerManager.getInstance(namedElement.getProject()).createSmartPsiElementPointer(namedElement);
    myText = LocalizeValue.localizeTODO("Rename '" + namedElement.getName() + "' to '" + myNewName + "'");
  }

  @Override
  public boolean isAvailable(ProblemDescriptor descriptor) {
    return myPointer.getElement() != null;
  }

  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    PsiNamedElement element = myPointer.getElement();
    if (element == null) {
      return;
    }
    element.setName(myNewName);
  }
}
