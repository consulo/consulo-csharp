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

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.component.util.Iconable;
import consulo.csharp.impl.ide.refactoring.introduceVariable.CSharpIntroduceLocalVariableHandler;
import consulo.csharp.impl.intention.localize.CSharpIntentionLocalize;
import consulo.csharp.impl.localize.CSharpErrorLocalize;
import consulo.csharp.lang.CSharpLanguage;
import consulo.csharp.lang.impl.psi.source.CSharpAssignmentExpressionImpl;
import consulo.csharp.lang.impl.psi.source.CSharpExpressionStatementImpl;
import consulo.dotnet.DotNetTypes;
import consulo.dotnet.psi.DotNetExpression;
import consulo.dotnet.psi.resolve.DotNetTypeRef;
import consulo.dotnet.psi.resolve.DotNetTypeRefUtil;
import consulo.language.Language;
import consulo.language.editor.intention.ElementIntentionTool;
import consulo.language.editor.intention.HighPriorityAction;
import consulo.language.editor.intention.IntentionContext;
import consulo.language.psi.PsiElement;
import consulo.language.psi.SyntheticElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.image.Image;
import org.jspecify.annotations.Nullable;


/**
 * @author michael.shumenko
 * @since Aug 09, 2015
 */
@ExtensionImpl
public class IntroduceLocalVariableIntention extends ElementIntentionTool implements Iconable, HighPriorityAction {
  @Override
  public String getId() {
    return "csharp.introduce.local.var";
  }

  @Override
  public Language getLanguage() {
    return CSharpLanguage.INSTANCE;
  }

  @Override
  public LocalizeValue[] getGroupPath() {
    return new LocalizeValue[0];
  }

  @Override
  public LocalizeValue getDescription() {
    return CSharpIntentionLocalize.introduceLocalVariableDescription();
  }

  @Override
  protected void applyFix(IntentionContext context, PsiElement element) {
    Project project = context.project();
    Editor editor = context.editor();
    new CSharpIntroduceLocalVariableHandler().invoke(project, editor, element.getContainingFile(), null);
  }

  @Override
  public boolean startInWriteAction() {
    return false;
  }

  @Override
  @RequiredUIAccess
  @RequiredReadAction
  protected @Nullable LocalizeValue getFixName(IntentionContext context, PsiElement psi) {
    CSharpExpressionStatementImpl exprStmt = PsiTreeUtil.getParentOfType(psi, CSharpExpressionStatementImpl.class);
    if (psi instanceof SyntheticElement || exprStmt == null) {
      return null;
    }

    DotNetExpression expression = exprStmt.getExpression();
    if (expression instanceof CSharpAssignmentExpressionImpl) {
      return null;
    }

    DotNetTypeRef ref = expression.toTypeRef(true);
    return !(ref == DotNetTypeRef.ERROR_TYPE || DotNetTypeRefUtil.isVmQNameEqual(ref, DotNetTypes.System.Void)) ? getName() : null;
  }

  @Override
  public Image getIcon(int flags) {
    return PlatformIconGroup.actionsRefactoringbulb();
  }

  @Override
  public LocalizeValue getName() {
    return CSharpErrorLocalize.intentionIntroduceVariableText();
  }
}
