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
import consulo.csharp.lang.psi.CSharpModifier;
import consulo.dotnet.psi.DotNetModifierList;
import consulo.dotnet.psi.DotNetModifierListOwner;
import consulo.language.editor.intention.ElementIntentionTool;
import consulo.language.editor.intention.IntentionContext;
import consulo.language.psi.PsiElement;
import consulo.localize.LocalizeValue;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.util.collection.ArrayUtil;
import consulo.util.lang.StringUtil;
import org.jspecify.annotations.Nullable;


/**
 * @author VISTALL
 * @since 31.08.14
 */
public abstract class AddXModifierFix extends ElementIntentionTool {
  private CSharpModifier[] myModifiers;

  public AddXModifierFix(CSharpModifier... modifiers) {
    myModifiers = modifiers;
  }

  @Override
  protected void applyFix(IntentionContext context, PsiElement element) {
    addModifiers(element);
  }

  public void addModifiers(PsiElement element) {
    DotNetModifierListOwner owner = CSharpIntentionUtil.findOwner(element);
    if (owner == null || !owner.isWritable()) {
      return;
    }

    DotNetModifierList modifierList = owner.getModifierList();
    if (modifierList == null) {
      return;
    }

    beforeAdd(modifierList);

    for (CSharpModifier modifier : ArrayUtil.reverseArray(myModifiers)) {
      modifierList.addModifier(modifier);
    }
  }

  protected void beforeAdd(DotNetModifierList modifierList) {

  }

  public boolean isAllow(DotNetModifierListOwner owner, CSharpModifier[] modifier) {
    return true;
  }

  @Override
  @RequiredUIAccess
  @RequiredReadAction
  protected @Nullable LocalizeValue getFixName(IntentionContext context, PsiElement element) {
    DotNetModifierListOwner owner = CSharpIntentionUtil.findOwner(element);
    return owner != null && !hasModifiers(owner) && isAllow(owner, myModifiers) && owner.isWritable() ? getName() : null;
  }

  @RequiredReadAction
  protected boolean hasModifiers(DotNetModifierListOwner owner) {
    for (CSharpModifier modifier : myModifiers) {
      if (!owner.hasModifier(modifier)) {
        return false;
      }
    }
    return true;
  }

  @Override
  public LocalizeValue getName() {
    return LocalizeValue.localizeTODO("Make " + StringUtil.join(myModifiers, modifier -> modifier.getPresentableText(), " "));
  }
}
