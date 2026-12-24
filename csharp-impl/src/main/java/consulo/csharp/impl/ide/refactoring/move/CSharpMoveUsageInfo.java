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
import consulo.dotnet.psi.DotNetNamedElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.usage.UsageInfo;

/**
 * A reference to a type or to a namespace whose declaration is about to get another namespace. The reference is bound to
 * the declaration again once the declaration has changed.
 *
 * @author VISTALL
 * @since 2019-07-20
 */
public class CSharpMoveUsageInfo extends UsageInfo {
    private final PsiReference myReference;
    private final DotNetNamedElement myDeclaration;

    @RequiredReadAction
    public CSharpMoveUsageInfo(PsiReference reference, DotNetNamedElement declaration) {
        super(reference.getElement());
        myReference = reference;
        myDeclaration = declaration;
    }

    @RequiredWriteAction
    public void retarget() {
        PsiElement element = myReference.getElement();
        if (element != null && element.isValid()) {
            myReference.bindToElement(myDeclaration);
        }
    }
}
