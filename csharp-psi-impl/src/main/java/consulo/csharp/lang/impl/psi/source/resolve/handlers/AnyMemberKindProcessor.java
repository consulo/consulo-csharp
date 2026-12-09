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
import consulo.csharp.lang.impl.psi.source.CSharpLambdaExpressionImplUtil;
import consulo.csharp.lang.impl.psi.source.CSharpReferenceExpressionImplUtil;
import consulo.csharp.lang.impl.psi.source.resolve.CSharpResolveOptions;
import consulo.csharp.lang.impl.psi.source.resolve.MethodResolveResult;
import consulo.csharp.lang.impl.psi.source.resolve.WeightUtil;
import consulo.csharp.lang.impl.psi.source.resolve.methodResolving.MethodGroupConversion;
import consulo.csharp.lang.impl.psi.source.resolve.methodResolving.MethodResolvePriorityInfo;
import consulo.csharp.lang.impl.psi.source.resolve.type.CSharpLambdaResolveResult;
import consulo.csharp.lang.psi.resolve.CSharpElementGroup;
import consulo.dotnet.psi.DotNetLikeMethodDeclaration;
import consulo.dotnet.psi.resolve.DotNetGenericExtractor;
import consulo.language.psi.PsiElement;
import consulo.language.psi.ResolveResult;
import consulo.language.psi.scope.GlobalSearchScope;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * @author VISTALL
 * @since 2015-07-27
 */
public class AnyMemberKindProcessor implements KindProcessor {
    @Override
    @RequiredReadAction
    public void process(
        CSharpResolveOptions options,
        DotNetGenericExtractor defaultExtractor,
        @Nullable PsiElement forceQualifierElement,
        Predicate<ResolveResult> processor
    ) {
        PsiElement element = options.getElement();
        GlobalSearchScope resolveScope = element.getResolveScope();
        boolean resolveFromParent = options.isResolveFromParent();
        List<MethodResolveResult> methodResolveResults = new ArrayList<>();

        CSharpReferenceExpressionImplUtil.processAnyMember(
            options,
            defaultExtractor,
            forceQualifierElement,
            result -> {
                PsiElement resolvedElement = result.getElement();
                if (resolvedElement instanceof CSharpElementGroup<?> elemGroup && resolveFromParent) {
                    CSharpLambdaResolveResult lambdaResolveResult = CSharpLambdaExpressionImplUtil.resolveLeftLambdaTypeRef(element);
                    if (lambdaResolveResult != null) {
                        for (PsiElement psiElement : elemGroup.getElements()) {
                            if (psiElement instanceof DotNetLikeMethodDeclaration methodDecl) {
                                MethodResolvePriorityInfo calc = MethodGroupConversion.calc(lambdaResolveResult, methodDecl, resolveScope);

                                methodResolveResults.add(MethodResolveResult.createResult(calc, psiElement, result));
                            }
                        }
                    }
                }
                else {
                    methodResolveResults.add(MethodResolveResult.createResult(MethodResolvePriorityInfo.TOP, result.getElement(), result));
                }
                return true;
            }
        );

        WeightUtil.sortAndProcess(methodResolveResults, processor, options.getElement());
    }
}
