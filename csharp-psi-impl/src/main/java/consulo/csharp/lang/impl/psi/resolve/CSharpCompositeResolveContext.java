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
import consulo.application.progress.ProgressManager;
import consulo.csharp.lang.CSharpCastType;
import consulo.csharp.lang.psi.CSharpConstructorDeclaration;
import consulo.csharp.lang.psi.CSharpConversionMethodDeclaration;
import consulo.csharp.lang.psi.CSharpIndexMethodDeclaration;
import consulo.csharp.lang.psi.CSharpMethodDeclaration;
import consulo.csharp.lang.psi.resolve.CSharpElementGroup;
import consulo.csharp.lang.psi.resolve.CSharpResolveContext;
import consulo.csharp.lang.util.ContainerUtil2;
import consulo.language.ast.IElementType;
import consulo.language.psi.PsiElement;
import consulo.project.Project;
import consulo.util.collection.SmartList;
import consulo.util.dataholder.UserDataHolder;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

/**
 * @author VISTALL
 * @since 2014-10-07
 */
public class CSharpCompositeResolveContext implements CSharpResolveContext {
    private final Project myProject;
    private final CSharpResolveContext[] myContexts;

    public CSharpCompositeResolveContext(Project project, CSharpResolveContext... contexts) {
        myProject = project;
        myContexts = contexts;
    }

    @Override
    @RequiredReadAction
    public @Nullable CSharpElementGroup<CSharpIndexMethodDeclaration> indexMethodGroup(boolean deep) {
        List<CSharpElementGroup<CSharpIndexMethodDeclaration>> groups = new SmartList<>();
        for (CSharpResolveContext context : myContexts) {
            CSharpElementGroup<CSharpIndexMethodDeclaration> elementGroup = context.indexMethodGroup(deep);
            if (elementGroup != null) {
                groups.add(elementGroup);
            }
        }
        return groups.isEmpty() ? null : new CSharpCompositeElementGroupImpl<>(myProject, groups);
    }

    @Override
    @RequiredReadAction
    public @Nullable CSharpElementGroup<CSharpConstructorDeclaration> constructorGroup() {
        List<CSharpElementGroup<CSharpConstructorDeclaration>> groups = new SmartList<>();
        for (CSharpResolveContext context : myContexts) {
            CSharpElementGroup<CSharpConstructorDeclaration> elementGroup = context.constructorGroup();
            if (elementGroup != null) {
                groups.add(elementGroup);
            }
        }
        return groups.isEmpty() ? null : new CSharpCompositeElementGroupImpl<>(myProject, groups);
    }

    @Override
    @RequiredReadAction
    public @Nullable CSharpElementGroup<CSharpConstructorDeclaration> deConstructorGroup() {
        List<CSharpElementGroup<CSharpConstructorDeclaration>> groups = new SmartList<>();
        for (CSharpResolveContext context : myContexts) {
            CSharpElementGroup<CSharpConstructorDeclaration> elementGroup = context.deConstructorGroup();
            if (elementGroup != null) {
                groups.add(elementGroup);
            }
        }
        return groups.isEmpty() ? null : new CSharpCompositeElementGroupImpl<>(myProject, groups);
    }

    @Override
    @RequiredReadAction
    public @Nullable CSharpElementGroup<CSharpMethodDeclaration> findOperatorGroupByTokenType(IElementType type, boolean deep) {
        List<CSharpElementGroup<CSharpMethodDeclaration>> groups = new SmartList<>();
        for (CSharpResolveContext context : myContexts) {
            CSharpElementGroup<CSharpMethodDeclaration> elementGroup = context.findOperatorGroupByTokenType(type, deep);
            if (elementGroup != null) {
                groups.add(elementGroup);
            }
        }
        return groups.isEmpty() ? null : new CSharpCompositeElementGroupImpl<>(myProject, groups);
    }

    @Override
    @RequiredReadAction
    public @Nullable CSharpElementGroup<CSharpConversionMethodDeclaration> findConversionMethodGroup(CSharpCastType castType, boolean deep) {
        List<CSharpElementGroup<CSharpConversionMethodDeclaration>> groups = new SmartList<>();
        for (CSharpResolveContext context : myContexts) {
            CSharpElementGroup<CSharpConversionMethodDeclaration> elementGroup = context.findConversionMethodGroup(castType, deep);
            if (elementGroup != null) {
                groups.add(elementGroup);
            }
        }
        return groups.isEmpty() ? null : new CSharpCompositeElementGroupImpl<>(myProject, groups);
    }

    @Override
    @RequiredReadAction
    public @Nullable CSharpElementGroup<CSharpMethodDeclaration> findExtensionMethodGroupByName(String name) {
        List<CSharpElementGroup<CSharpMethodDeclaration>> groups = new SmartList<>();
        for (CSharpResolveContext context : myContexts) {
            CSharpElementGroup<CSharpMethodDeclaration> elementGroup = context.findExtensionMethodGroupByName(name);
            if (elementGroup != null) {
                groups.add(elementGroup);
            }
        }
        return groups.isEmpty() ? null : new CSharpCompositeElementGroupImpl<>(myProject, groups);
    }

    @Override
    @RequiredReadAction
    public boolean processExtensionMethodGroups(Predicate<CSharpMethodDeclaration> processor) {
        for (CSharpResolveContext context : myContexts) {
            if (!context.processExtensionMethodGroups(processor)) {
                return false;
            }
        }
        return true;
    }

    @Override
    @RequiredReadAction
    public Collection<PsiElement> findByName(String name, boolean deep, UserDataHolder holder) {
        List<Collection<? extends PsiElement>> list = new SmartList<>();
        for (CSharpResolveContext context : myContexts) {
            Collection<PsiElement> byName = context.findByName(name, deep, holder);
            list.add(byName);
        }
        return ContainerUtil2.concat(list);
    }

    @Override
    @RequiredReadAction
    public boolean processElements(Predicate<PsiElement> processor, boolean deep) {
        for (CSharpResolveContext context : myContexts) {
            ProgressManager.checkCanceled();

            if (!context.processElements(processor, deep)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public PsiElement getElement() {
        throw new IllegalArgumentException("Composite context");
    }

    public CSharpResolveContext[] getContexts() {
        return myContexts;
    }
}
