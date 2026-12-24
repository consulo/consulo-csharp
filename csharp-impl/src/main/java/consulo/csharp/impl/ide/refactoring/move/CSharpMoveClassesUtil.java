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
package consulo.csharp.impl.ide.refactoring.move;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.access.RequiredWriteAction;
import consulo.csharp.lang.impl.psi.CSharpRecursiveElementVisitor;
import consulo.csharp.lang.psi.CSharpNamespaceDeclaration;
import consulo.csharp.lang.psi.CSharpTypeDeclaration;
import consulo.dotnet.psi.DotNetNamedElement;
import consulo.dotnet.psi.resolve.DotNetNamespaceAsElement;
import consulo.dotnet.psi.resolve.DotNetPsiSearcher;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.search.ReferencesSearch;
import consulo.usage.UsageInfo;
import consulo.util.lang.Couple;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The usages of the types and namespaces of an element that gets another namespace - a moved file, a namespace
 * declaration that is renamed.
 *
 * @author VISTALL
 * @since 2019-07-20
 */
public class CSharpMoveClassesUtil {
    private CSharpMoveClassesUtil() {
    }

    /**
     * The references to the types and namespaces declared in the element. Each one is a {@link CSharpMoveUsageInfo}, for
     * {@link #retargetUsages(UsageInfo[])} after the declarations have changed.
     */
    @RequiredReadAction
    public static List<UsageInfo> findUsages(PsiElement element) {
        List<UsageInfo> result = new ArrayList<>();
        for (Couple<DotNetNamedElement> couple : findTypesAndNamespaces(element)) {
            DotNetNamedElement target = couple.getSecond();

            for (PsiReference reference : ReferencesSearch.search(target, mapScope(target))) {
                result.add(new CSharpMoveUsageInfo(reference, couple.getFirst()));
            }
        }
        return result;
    }

    /**
     * Binds the references found by {@link #findUsages(PsiElement)} to their declarations again; other usages are left alone.
     */
    @RequiredWriteAction
    public static void retargetUsages(UsageInfo[] usages) {
        for (UsageInfo usage : usages) {
            if (usage instanceof CSharpMoveUsageInfo moveUsage) {
                moveUsage.retarget();
            }
        }
    }

    @RequiredReadAction
    private static GlobalSearchScope mapScope(DotNetNamedElement element) {
        if (element instanceof DotNetNamespaceAsElement) {
            return GlobalSearchScope.projectScope(element.getProject());
        }
        return element.getResolveScope();
    }

    /**
     * Return couple of elements.
     * <p>
     * If first element is type - second will be same element
     * <p>
     * if first element is namespace declaration - second will namespace as element (global namespace object not c# file declaration);
     * a namespace declaration whose namespace is not found is left out
     */
    private static Set<Couple<DotNetNamedElement>> findTypesAndNamespaces(PsiElement element) {
        Set<Couple<DotNetNamedElement>> result = new LinkedHashSet<>();
        element.accept(new CSharpRecursiveElementVisitor() {
            @Override
            public void visitTypeDeclaration(CSharpTypeDeclaration declaration) {
                super.visitTypeDeclaration(declaration);

                result.add(Couple.of(declaration, declaration));
            }

            @Override
            @RequiredReadAction
            public void visitNamespaceDeclaration(CSharpNamespaceDeclaration declaration) {
                super.visitNamespaceDeclaration(declaration);

                DotNetPsiSearcher searcher = DotNetPsiSearcher.getInstance(declaration.getProject());
                DotNetNamespaceAsElement namespace =
                    searcher.findNamespace(declaration.getPresentableQName(), GlobalSearchScope.projectScope(declaration.getProject()));

                // nothing is known under that name (a namespace without types, a file out of the project): no usages to look for
                if (namespace != null) {
                    result.add(Couple.<DotNetNamedElement>of(declaration, namespace));
                }
            }
        });
        return result;
    }
}
