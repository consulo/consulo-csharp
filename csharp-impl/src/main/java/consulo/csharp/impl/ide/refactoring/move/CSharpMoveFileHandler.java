/*
 * Copyright 2013-2026 consulo.io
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
package consulo.csharp.impl.ide.refactoring.move;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.access.RequiredWriteAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.csharp.lang.psi.CSharpFile;
import consulo.csharp.lang.psi.CSharpNamespaceDeclaration;
import consulo.dotnet.module.DotNetNamespaceGeneratePolicy;
import consulo.dotnet.module.extension.DotNetSimpleModuleExtension;
import consulo.language.editor.refactoring.move.MoveFileHandler;
import consulo.language.editor.refactoring.util.CommonRefactoringUtil;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.IncorrectOperationException;
import consulo.language.util.ModuleUtilCore;
import consulo.usage.UsageInfo;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * A moved C# file gets the namespace of its new directory, and the references to its types and namespaces follow.
 *
 * @author VISTALL
 * @since 2019-07-20
 */
@ExtensionImpl(id = "csharp")
public class CSharpMoveFileHandler extends MoveFileHandler {
    @Override
    public boolean canProcessElement(PsiFile element) {
        return element instanceof CSharpFile;
    }

    @Override
    public void prepareMovedFile(PsiFile file, PsiDirectory moveDestination, Map<PsiElement, PsiElement> oldToNewMap) {
    }

    @Override
    @RequiredReadAction
    public @Nullable List<UsageInfo> findUsages(
        PsiFile psiFile,
        PsiDirectory newParent,
        boolean searchInComments,
        boolean searchInNonJavaFiles
    ) {
        List<UsageInfo> usages = CSharpMoveClassesUtil.findUsages(psiFile);
        return usages.isEmpty() ? null : usages;
    }

    @Override
    @RequiredWriteAction
    public void retargetUsages(List<UsageInfo> usageInfos, Map<PsiElement, PsiElement> oldToNewMap) {
        UsageInfo[] usages = usageInfos.toArray(UsageInfo.EMPTY_ARRAY);
        // the last usage of an element first, so that binding one does not break the ones before it
        CommonRefactoringUtil.sortDepthFirstRightLeftOrder(usages);
        CSharpMoveClassesUtil.retargetUsages(usages);
    }

    @Override
    @RequiredWriteAction
    public void updateMovedFile(PsiFile file) throws IncorrectOperationException {
        for (CSharpNamespaceDeclaration declaration : PsiTreeUtil.getChildrenOfTypeAsList(file, CSharpNamespaceDeclaration.class)) {
            updateNamespace(declaration);
        }
    }

    @RequiredWriteAction
    private static void updateNamespace(CSharpNamespaceDeclaration declaration) {
        DotNetSimpleModuleExtension extension = ModuleUtilCore.getExtension(declaration, DotNetSimpleModuleExtension.class);
        if (extension == null) {
            return;
        }

        DotNetNamespaceGeneratePolicy namespaceGeneratePolicy = extension.getNamespaceGeneratePolicy();

        String expectedNamespace = namespaceGeneratePolicy.calculateNamespace(declaration.getContainingFile().getContainingDirectory());
        if (expectedNamespace == null) {
            return;
        }

        declaration.setNamespace(expectedNamespace);
    }
}
