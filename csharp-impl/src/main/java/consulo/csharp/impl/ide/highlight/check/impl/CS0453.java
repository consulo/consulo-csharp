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

package consulo.csharp.impl.ide.highlight.check.impl;

import consulo.annotation.access.RequiredReadAction;
import consulo.csharp.impl.ide.highlight.CSharpHighlightContext;
import consulo.csharp.impl.ide.highlight.check.CompilerCheck;
import consulo.csharp.lang.impl.psi.CSharpFileFactory;
import consulo.csharp.lang.psi.CSharpNullableType;
import consulo.csharp.module.extension.CSharpLanguageVersion;
import consulo.dotnet.psi.DotNetType;
import consulo.dotnet.psi.resolve.DotNetTypeRef;
import consulo.dotnet.psi.resolve.DotNetTypeResolveResult;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.psi.PsiElement;
import consulo.language.psi.SmartPointerManager;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

/**
 * @author VISTALL
 * @since 15.09.14
 */
public class CS0453 extends CompilerCheck<DotNetType> {
  public static class DeleteQuestMarkQuickFix implements LocalQuickFix {
    private LocalizeValue myText = LocalizeValue.empty();

    private SmartPsiElementPointer<CSharpNullableType> myPointer;

    @Override
    public LocalizeValue getName() {
        return myText;
    }

    public DeleteQuestMarkQuickFix(CSharpNullableType nullableType) {
      myPointer = SmartPointerManager.getInstance(nullableType.getProject()).createSmartPsiElementPointer(nullableType);
      myText = LocalizeValue.localizeTODO("Remove '?'");
    }

    @Override
    public boolean isAvailable(ProblemDescriptor descriptor) {
      return myPointer.getElement() != null;
    }

    @Override
    public void applyFix(Project project, ProblemDescriptor descriptor) {
      CSharpNullableType element = myPointer.getElement();
      if (element == null) {
        return;
      }

      DotNetType innerType = element.getInnerType();
      if (innerType == null) {
        return;
      }

      DotNetType type = CSharpFileFactory.createMaybeStubType(project, innerType.getText(), element);
      element.replace(type);
    }
  }

  @RequiredReadAction
  @Nullable
  @Override
  public CompilerCheckBuilder checkImpl(CSharpLanguageVersion languageVersion,
                                        CSharpHighlightContext highlightContext,
                                        DotNetType type) {
    // G<string> of where T : struct
    ConstraintCheckUtil.Violation violation = ConstraintCheckUtil.getViolation(type);
    if (violation != null && violation.code().equals("CS0453")) {
      return newBuilder(ConstraintCheckUtil.getLocation(type, violation), formatTypeRef(type.toTypeRef()), violation.parameter().getName(), formatElement(violation.owner()));
    }

    // string? before C# 8 - nullable is of a value type; C# 8 have special handle
    if (!(type instanceof CSharpNullableType element) || languageVersion.isAtLeast(CSharpLanguageVersion._8_0)) {
      return null;
    }

    DotNetType innerType = element.getInnerType();
    if (innerType == null) {
      return null;
    }
    DotNetTypeRef dotNetTypeRef = innerType.toTypeRef();

    DotNetTypeResolveResult typeResolveResult = dotNetTypeRef.resolve();

    if (!typeResolveResult.isNullable()) {
      return null;
    }
    PsiElement questElement = element.getQuestElement();
    return newBuilder(questElement, formatTypeRef(dotNetTypeRef), "T", "System.Nullable<T>").withQuickFix(new DeleteQuestMarkQuickFix(element));
  }
}
