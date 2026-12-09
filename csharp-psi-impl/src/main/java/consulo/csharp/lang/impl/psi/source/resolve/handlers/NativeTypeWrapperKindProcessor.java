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
package consulo.csharp.lang.impl.psi.source.resolve.handlers;

import consulo.annotation.access.RequiredReadAction;
import consulo.csharp.lang.impl.psi.msil.CSharpTransform;
import consulo.csharp.lang.impl.psi.source.CSharpNativeTypeImplUtil;
import consulo.csharp.lang.impl.psi.source.resolve.CSharpResolveOptions;
import consulo.csharp.lang.impl.psi.source.resolve.CSharpResolveResult;
import consulo.csharp.lang.psi.CSharpReferenceExpression;
import consulo.dotnet.psi.resolve.DotNetGenericExtractor;
import consulo.dotnet.psi.resolve.DotNetPsiSearcher;
import consulo.language.psi.PsiElement;
import consulo.language.psi.ResolveResult;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;

/**
 * @author VISTALL
 * @since 2015-07-27
 */
public class NativeTypeWrapperKindProcessor implements KindProcessor {
    @Override
    @RequiredReadAction
    public void process(
        CSharpResolveOptions options,
        DotNetGenericExtractor defaultExtractor,
        @Nullable PsiElement forceQualifierElement,
        Predicate<ResolveResult> processor
    ) {
        PsiElement element = options.getElement();

        PsiElement nativeElement = ((CSharpReferenceExpression) element).getReferenceElement();
        assert nativeElement != null;

        String nativeRuntimeType = CSharpNativeTypeImplUtil.ourElementToQTypes.get(nativeElement.getNode().getElementType());
        if (nativeRuntimeType == null) {
            return;
        }
        PsiElement psiElement = DotNetPsiSearcher.getInstance(element.getProject())
            .findType(nativeRuntimeType, element.getResolveScope(), CSharpTransform.INSTANCE);
        if (psiElement == null) {
            return;
        }
        processor.test(new CSharpResolveResult(psiElement, true));
    }
}
