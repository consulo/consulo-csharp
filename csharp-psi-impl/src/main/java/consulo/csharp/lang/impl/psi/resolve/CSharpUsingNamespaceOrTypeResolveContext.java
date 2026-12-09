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
package consulo.csharp.lang.impl.psi.resolve;

import consulo.annotation.access.RequiredReadAction;
import consulo.application.util.NotNullLazyValue;
import consulo.csharp.lang.psi.CSharpMethodDeclaration;
import consulo.csharp.lang.psi.CSharpUsingListChild;
import consulo.csharp.lang.psi.CSharpUsingNamespaceStatement;
import consulo.csharp.lang.psi.CSharpUsingTypeStatement;
import consulo.csharp.lang.psi.resolve.CSharpElementGroup;
import consulo.csharp.lang.psi.resolve.CSharpResolveContext;
import consulo.dotnet.psi.resolve.DotNetGenericExtractor;
import consulo.dotnet.psi.resolve.DotNetTypeRef;
import consulo.dotnet.psi.resolve.DotNetTypeResolveResult;
import consulo.language.psi.PsiElement;
import consulo.util.dataholder.UserDataHolder;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.function.Predicate;

/**
 * @author VISTALL
 * @since 2016-03-05
 */
public class CSharpUsingNamespaceOrTypeResolveContext implements CSharpResolveContext {
    private CSharpUsingListChild myUsingListChild;

    private NotNullLazyValue<CSharpResolveContext> myContextValue = new NotNullLazyValue<>() {
        @Override
        @RequiredReadAction
        protected CSharpResolveContext compute() {
            PsiElement targetElement = null;
            DotNetGenericExtractor extractor = DotNetGenericExtractor.EMPTY;

            if (myUsingListChild instanceof CSharpUsingNamespaceStatement) {
                targetElement = ((CSharpUsingNamespaceStatement) myUsingListChild).resolve();
            }
            else if (myUsingListChild instanceof CSharpUsingTypeStatement) {
                DotNetTypeRef typeRef = ((CSharpUsingTypeStatement) myUsingListChild).getTypeRef();

                DotNetTypeResolveResult typeResolveResult = typeRef.resolve();
                targetElement = typeResolveResult.getElement();
                extractor = typeResolveResult.getGenericExtractor();
            }
            if (targetElement == null) {
                return CSharpResolveContext.EMPTY;
            }
            return CSharpResolveContextUtil.createContext(extractor, myUsingListChild.getResolveScope(), targetElement);
        }
    };

    public CSharpUsingNamespaceOrTypeResolveContext(CSharpUsingListChild usingListChild) {
        myUsingListChild = usingListChild;
    }

    @Override
    public PsiElement getElement() {
        return myUsingListChild;
    }

    @RequiredReadAction
    @Nullable
    @Override
    public CSharpElementGroup<CSharpMethodDeclaration> findExtensionMethodGroupByName(String name) {
        return myContextValue.getValue().findExtensionMethodGroupByName(name);
    }

    @Override
    @RequiredReadAction
    public boolean processExtensionMethodGroups(Predicate<CSharpMethodDeclaration> processor) {
        return myContextValue.getValue().processExtensionMethodGroups(processor);
    }

    @Override
    @RequiredReadAction
    public boolean processElements(Predicate<PsiElement> processor, boolean deep) {
        return myContextValue.getValue().processElements(processor, deep);
    }

    @Override
    @RequiredReadAction
    public Collection<PsiElement> findByName(String name, boolean deep, UserDataHolder holder) {
        return myContextValue.getValue().findByName(name, deep, holder);
    }
}
