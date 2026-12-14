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

import consulo.util.concurrent.coroutine.Coroutine;
import consulo.navigation.NavigationResult;
import consulo.navigation.NavigationRequest;
import consulo.navigation.NavigateOptions;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.access.RequiredWriteAction;
import consulo.application.progress.ProgressManager;
import consulo.csharp.lang.CSharpLanguage;
import consulo.csharp.lang.impl.psi.source.resolve.type.CSharpOperatorNameHelper;
import consulo.csharp.lang.psi.resolve.CSharpElementGroup;
import consulo.language.ast.IElementType;
import consulo.language.impl.psi.LightElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiManager;
import consulo.language.psi.PsiNamedElement;
import consulo.language.psi.resolve.PsiScopeProcessor;
import consulo.language.psi.resolve.ResolveState;
import consulo.language.util.IncorrectOperationException;
import consulo.navigation.Navigatable;
import consulo.project.Project;

import java.util.Collection;
import java.util.function.Predicate;

/**
 * @author VISTALL
 * @since 2014-09-29
 */
public class CSharpElementGroupImpl<T extends PsiElement> extends LightElement implements CSharpElementGroup<T> {
    private final Object myKey;
    private final Collection<T> myElements;

    public CSharpElementGroupImpl(Project project, Object key, Collection<T> elements) {
        super(PsiManager.getInstance(project), CSharpLanguage.INSTANCE);
        myKey = key;
        myElements = elements;
    }

    @Override
    public boolean processDeclarations(PsiScopeProcessor processor, ResolveState state, PsiElement lastParent, PsiElement place) {
        for (T element : myElements) {
            ProgressManager.checkCanceled();

            if (!processor.execute(element, state)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public String getName() {
        if (myKey instanceof IElementType elemType) {
            return CSharpOperatorNameHelper.getOperatorName(elemType);
        }
        return myKey.toString();
    }

    @Override
    @RequiredWriteAction
    public PsiElement setName(String name) throws IncorrectOperationException {
        for (T element : myElements) {
            if (element instanceof PsiNamedElement namedElem) {
                namedElem.setName(name);
            }
        }
        return this;
    }

    @Override
    public Collection<T> getElements() {
        return myElements;
    }

    @Override
    public boolean process(Predicate<? super T> processor) {
        for (T element : myElements) {
            ProgressManager.checkCanceled();

            if (!processor.test(element)) {
                return false;
            }
        }
        return true;
    }

    @Override
    @RequiredReadAction
    public NavigateOptions calcNavigateOptions() {
        return NavigateOptions.SOURCE;
    }

    @Override
    public Coroutine<NavigationRequest, NavigationResult> navigateAsync() {
        return Navigatable.navigationTo(request -> {
            for (PsiElement element : getElements()) {
                if (element instanceof Navigatable n) {
                    return n;
                }
            }
            return null;
        });
    }

    @Override
    public Object getKey() {
        return myKey;
    }

    @Override
    public String toString() {
        return "CSharpElementGroup: " + getName();
    }
}
