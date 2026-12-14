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

package consulo.csharp.lang.impl.psi.light;

import consulo.util.concurrent.coroutine.Coroutine;
import consulo.navigation.NavigationResult;
import consulo.navigation.NavigationRequest;
import consulo.navigation.NavigateOptions;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.access.RequiredWriteAction;
import consulo.csharp.lang.CSharpPreprocessorLanguage;
import consulo.csharp.lang.internal.CSharpLanguageInternal;
import consulo.csharp.lang.psi.CSharpPreprocessorVariable;
import consulo.language.impl.psi.LightElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.util.IncorrectOperationException;
import consulo.module.Module;
import consulo.navigation.Navigatable;
import consulo.util.lang.Comparing;
import org.jspecify.annotations.Nullable;

/**
 * @author VISTALL
 * @since 18-May-17
 */
public class CSharpPreprocessorLightVariable extends LightElement implements CSharpPreprocessorVariable {
    @Nullable
    private final Module myModule;
    private final PsiElement myTarget;
    private final String myName;

    public CSharpPreprocessorLightVariable(@Nullable Module module, PsiElement target, String name) {
        super(PsiManager.getInstance(target.getProject()), CSharpPreprocessorLanguage.INSTANCE);
        myModule = module;
        myTarget = target;
        myName = name;
    }

    @Override
    public int getTextOffset() {
        PsiElement nameIdentifier = getNameIdentifier();
        return nameIdentifier == null ? super.getTextOffset() : nameIdentifier.getTextOffset();
    }

    @RequiredReadAction
    @Nullable
    @Override
    public PsiElement getNameIdentifier() {
        return myTarget;
    }

    @Override
    public PsiFile getContainingFile() {
        return myTarget.getContainingFile();
    }

    @Override
    public boolean isEquivalentTo(PsiElement another) {
        return another instanceof CSharpPreprocessorVariable && Comparing.equal(myName, ((CSharpPreprocessorVariable) another).getName());
    }

    @RequiredReadAction
    @Override
    public String getName() {
        return myName;
    }

    @Override
    public String toString() {
        return myName;
    }

    @Override
    public NavigateOptions calcNavigateOptions() {
        return NavigateOptions.SOURCE;
    }

    @Override
    public Coroutine<NavigationRequest, NavigationResult> navigateAsync() {
        if (myModule == null) {
            return ((Navigatable) myTarget).navigateAsync();
        }
        return Navigatable.uiNavigation(request -> {
            CSharpLanguageInternal internal = myModule.getApplication().getInstance(CSharpLanguageInternal.class);

            internal.openModuleSettings(myModule);
        });
    }

    @Override
    public boolean isValid() {
        return myTarget.isValid();
    }

    @RequiredWriteAction
    @Override
    public PsiElement setName(String name) throws IncorrectOperationException {
        return null;
    }

    @Override
    public boolean isGlobal() {
        return myModule != null;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof PsiElement && isEquivalentTo((PsiElement) obj);
    }
}
