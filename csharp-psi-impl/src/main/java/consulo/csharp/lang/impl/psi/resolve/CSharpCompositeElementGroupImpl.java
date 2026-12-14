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
import consulo.csharp.lang.CSharpLanguage;
import consulo.csharp.lang.psi.resolve.CSharpElementGroup;
import consulo.language.impl.psi.LightElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiManager;
import consulo.language.psi.resolve.PsiScopeProcessor;
import consulo.language.psi.resolve.ResolveState;
import consulo.language.util.IncorrectOperationException;
import consulo.navigation.Navigatable;
import consulo.project.Project;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

/**
 * @author VISTALL
 * @since 2014-10-07
 */
public class CSharpCompositeElementGroupImpl<T extends PsiElement> extends LightElement implements CSharpElementGroup<T> {
    private final List<CSharpElementGroup<T>> myGroups;

    public CSharpCompositeElementGroupImpl(Project project, List<CSharpElementGroup<T>> groups) {
        super(PsiManager.getInstance(project), CSharpLanguage.INSTANCE);
        myGroups = groups;
    }

    @Override
    public String getName() {
        return myGroups.get(0).getName();
    }

    @Override
    public Object getKey() {
        return myGroups.get(0).getKey();
    }

    @Override
    public PsiElement setName(String name) throws IncorrectOperationException {
        for (CSharpElementGroup<T> group : myGroups) {
            group.setName(name);
        }
        return this;
    }

    @Override
    public String toString() {
        return "CSharpCompositeElementGroup: " + getName();
    }

    @Override
    public NavigateOptions calcNavigateOptions() {
        return NavigateOptions.SOURCE;
    }

    @Override
    public Coroutine<NavigationRequest, NavigationResult> navigateAsync() {
        return Navigatable.navigationTo(request -> {
            Navigatable[] found = new Navigatable[1];
            process(t -> {
                if (t instanceof Navigatable n) {
                    found[0] = n;
                    return false;
                }
                return true;
            });
            return found[0];
        });
    }

    @Override
    public boolean processDeclarations(PsiScopeProcessor processor, ResolveState state, PsiElement lastParent, PsiElement place) {
        for (CSharpElementGroup<T> element : myGroups) {
            if (!processor.execute(element, state)) {
                return false;
            }
        }
        return true;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Collection<T> getElements() {
        List list = new ArrayList<PsiElement>();
        for (CSharpElementGroup<T> group : myGroups) {
            list.addAll(group.getElements());
        }
        return list;
    }

    @Override
    public boolean process(Predicate<? super T> processor) {
        for (CSharpElementGroup<T> group : myGroups) {
            if (!group.process(processor)) {
                return false;
            }
        }
        return true;
    }
}
