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
import consulo.csharp.lang.psi.CSharpTypeDefStatement;
import consulo.csharp.lang.psi.resolve.CSharpResolveContext;
import consulo.language.psi.PsiElement;
import consulo.util.dataholder.UserDataHolder;

import java.util.Collection;
import java.util.Collections;
import java.util.function.Predicate;

/**
 * @author VISTALL
 * @since 2016-03-05
 */
public class CSharpTypeDefResolveContext implements CSharpResolveContext {
    private CSharpTypeDefStatement myStatement;
    private String myName;

    @RequiredReadAction
    public CSharpTypeDefResolveContext(CSharpTypeDefStatement statement) {
        myStatement = statement;
        myName = myStatement.getName();
    }

    @Override
    @RequiredReadAction
    public boolean processElements(Predicate<PsiElement> processor, boolean deep) {
        return processor.test(myStatement);
    }

    @Override
    @RequiredReadAction
    public Collection<PsiElement> findByName(String name, boolean deep, UserDataHolder holder) {
        return name.equals(myName) ? Collections.singletonList(myStatement) : Collections.emptyList();
    }

    @Override
    public PsiElement getElement() {
        return myStatement;
    }
}
