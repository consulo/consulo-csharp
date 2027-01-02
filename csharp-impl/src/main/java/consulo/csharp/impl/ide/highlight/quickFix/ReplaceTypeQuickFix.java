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

import consulo.csharp.lang.impl.psi.CSharpTypeRefPresentationUtil;
import consulo.csharp.lang.impl.psi.fragment.CSharpFragmentFactory;
import consulo.csharp.lang.impl.psi.fragment.CSharpFragmentFileImpl;
import consulo.dotnet.psi.DotNetType;
import consulo.dotnet.psi.resolve.DotNetTypeRef;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.psi.SmartPointerManager;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.project.Project;


/**
 * @author VISTALL
 * @since 14.12.14
 */
public class ReplaceTypeQuickFix implements LocalQuickFix {
    private LocalizeValue myText = LocalizeValue.empty();

    @Override
    public LocalizeValue getName() {
        return myText;
    }

  private final SmartPsiElementPointer<DotNetType> myPointer;
  private final String myTypeText;

  public ReplaceTypeQuickFix(DotNetType type, DotNetTypeRef typeRef) {
    myPointer = SmartPointerManager.getInstance(type.getProject()).createSmartPsiElementPointer(type);

    myTypeText = CSharpTypeRefPresentationUtil.buildShortText(typeRef);
    myText = LocalizeValue.localizeTODO("Replace '" + type.getText() + "' by '" + myTypeText + "'");
  }

  @Override
  public boolean isAvailable(ProblemDescriptor descriptor) {
    return myPointer.getElement() != null;
  }

  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    DotNetType element = myPointer.getElement();
    if (element == null) {
      return;
    }

    CSharpFragmentFileImpl typeFragment = CSharpFragmentFactory.createTypeFragment(project, myTypeText, element);

    DotNetType newType = PsiTreeUtil.getChildOfType(typeFragment, DotNetType.class);
    if (newType == null) {
      return;
    }

    element.replace(newType);
  }
}
