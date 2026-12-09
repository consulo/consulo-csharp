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
import consulo.csharp.lang.impl.psi.source.resolve.CSharpResolveOptions;
import consulo.csharp.lang.impl.psi.source.resolve.CSharpResolveResult;
import consulo.csharp.lang.impl.psi.source.resolve.MethodResolveResult;
import consulo.csharp.lang.impl.psi.source.resolve.methodResolving.MethodResolvePriorityInfo;
import consulo.csharp.lang.impl.psi.source.resolve.methodResolving.arguments.NCallArgument;
import consulo.csharp.lang.impl.psi.source.resolve.util.CSharpResolveUtil;
import consulo.csharp.lang.psi.CSharpCallArgumentListOwner;
import consulo.csharp.lang.psi.resolve.CSharpNamedResolveSelector;
import consulo.csharp.lang.psi.resolve.CSharpResolveSelector;
import consulo.dotnet.psi.resolve.DotNetGenericExtractor;
import consulo.language.psi.PsiElement;
import consulo.language.psi.ResolveResult;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;

/**
 * @author VISTALL
 * @since 2015-07-27
 */
public class ParameterKindProcessor implements KindProcessor {
    @Override
    @RequiredReadAction
    public void process(
        CSharpResolveOptions options,
        DotNetGenericExtractor defaultExtractor,
        @Nullable PsiElement forceQualifierElement,
        Predicate<ResolveResult> processor
    ) {
        CSharpCallArgumentListOwner callArgumentListOwner = options.getCallArgumentListOwner();

        CSharpResolveSelector selector = options.getSelector();

        if (callArgumentListOwner == null) {
            return;
        }

        ResolveResult[] resolveResults = callArgumentListOwner.multiResolve(false);
        ResolveResult goodResolveResult = CSharpResolveUtil.findValidOrFirstMaybeResult(resolveResults);

        if (goodResolveResult == null) {
            return;
        }

        if (!(goodResolveResult instanceof MethodResolveResult methodResolveResult)) {
            return;
        }

        MethodResolvePriorityInfo ourCalcResult = methodResolveResult.getCalcResult();

        for (NCallArgument o : ourCalcResult.getArguments()) {
            PsiElement parameterElement = o.getParameterElement();
            if (parameterElement != null) {
                if (selector != null) {
                    String parameterName = o.getParameterName();
                    assert parameterName != null;
                    if (selector instanceof CSharpNamedResolveSelector namedResolveSelector
                        && namedResolveSelector.isNameEqual(parameterName)) {
                        processor.test(new CSharpResolveResult(parameterElement));
                    }
                }
                else {
                    processor.test(new CSharpResolveResult(parameterElement));
                }
            }
        }
    }
}
