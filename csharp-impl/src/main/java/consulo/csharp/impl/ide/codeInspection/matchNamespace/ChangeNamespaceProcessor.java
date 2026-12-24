/*
 * Copyright 2013-2019 consulo.io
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

package consulo.csharp.impl.ide.codeInspection.matchNamespace;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.access.RequiredWriteAction;
import consulo.csharp.impl.ide.refactoring.move.CSharpMoveClassesUtil;
import consulo.csharp.lang.psi.CSharpNamespaceProvider;
import consulo.language.editor.refactoring.BaseRefactoringProcessor;
import consulo.language.psi.PsiElement;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.usage.UsageInfo;
import consulo.usage.UsageViewDescriptor;

import org.jspecify.annotations.Nullable;

/**
 * @author VISTALL
 * @since 2019-07-24
 */
public class ChangeNamespaceProcessor extends BaseRefactoringProcessor {
    class UsageViewDescriptorImpl implements UsageViewDescriptor {
        @Override
        public PsiElement[] getElements() {
            return new PsiElement[]{myNamespaceProvider};
        }

        @Override
        public String getProcessedElementsHeader() {
            return getCommandName().get();
        }

        @Override
        public String getCodeReferencesText(int usagesCount, int filesCount) {
            return null;
        }

        @Nullable
        @Override
        public String getCommentReferencesText(int usagesCount, int filesCount) {
            return null;
        }
    }

    private final CSharpNamespaceProvider myNamespaceProvider;
    private final String myExpectedNamespace;

    protected ChangeNamespaceProcessor(
        Project project,
        CSharpNamespaceProvider namespaceProvider,
        String expectedNamespace
    ) {
        super(project);
        myNamespaceProvider = namespaceProvider;
        myExpectedNamespace = expectedNamespace;
    }

    @Override
    protected UsageViewDescriptor createUsageViewDescriptor(UsageInfo[] usages) {
        return new UsageViewDescriptorImpl();
    }

    @Override
    @RequiredReadAction
    protected UsageInfo[] findUsages() {
        return CSharpMoveClassesUtil.findUsages(myNamespaceProvider).toArray(UsageInfo.EMPTY_ARRAY);
    }

    @Override
    @RequiredWriteAction
    protected void performRefactoring(UsageInfo[] usages) {
        myNamespaceProvider.setNamespace(myExpectedNamespace);

        CSharpMoveClassesUtil.retargetUsages(usages);
    }

    @Override
    protected LocalizeValue getCommandName() {
        return LocalizeValue.localizeTODO("Change namespace to '" + myExpectedNamespace + "'");
    }
}
