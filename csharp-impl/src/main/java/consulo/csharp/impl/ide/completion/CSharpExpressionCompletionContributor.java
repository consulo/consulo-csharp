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
package consulo.csharp.impl.ide.completion;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.access.RequiredWriteAction;
import consulo.application.progress.ProgressManager;
import consulo.codeEditor.Editor;
import consulo.csharp.impl.ide.CSharpLookupElementBuilder;
import consulo.csharp.impl.ide.completion.expected.ExpectedTypeInfo;
import consulo.csharp.impl.ide.completion.insertHandler.CSharpTailInsertHandler;
import consulo.csharp.impl.ide.completion.item.CSharpTypeLikeLookupElement;
import consulo.csharp.impl.ide.completion.patterns.CSharpPatterns;
import consulo.csharp.impl.ide.completion.util.SpaceInsertHandler;
import consulo.csharp.impl.ide.completion.weigher.CSharpInheritCompletionWeigher;
import consulo.csharp.lang.impl.ide.codeStyle.CSharpCodeGenerationSettings;
import consulo.csharp.lang.impl.psi.CSharpContextUtil;
import consulo.csharp.lang.impl.psi.CSharpTokenSets;
import consulo.csharp.lang.impl.psi.CSharpTypeRefPresentationUtil;
import consulo.csharp.lang.impl.psi.CSharpTypeUtil;
import consulo.csharp.lang.impl.psi.source.*;
import consulo.csharp.lang.impl.psi.source.resolve.CSharpResolveOptions;
import consulo.csharp.lang.impl.psi.source.resolve.type.CSharpGenericExtractor;
import consulo.csharp.lang.impl.psi.source.resolve.type.CSharpLambdaResolveResult;
import consulo.csharp.lang.impl.psi.source.resolve.type.CSharpLambdaTypeRef;
import consulo.csharp.lang.impl.psi.source.resolve.type.CSharpRefTypeRef;
import consulo.csharp.lang.impl.psi.source.resolve.util.CSharpMethodImplUtil;
import consulo.csharp.lang.psi.*;
import consulo.csharp.module.extension.CSharpLanguageVersion;
import consulo.csharp.module.extension.CSharpModuleUtil;
import consulo.dotnet.DotNetTypes;
import consulo.dotnet.psi.*;
import consulo.dotnet.psi.resolve.DotNetGenericExtractor;
import consulo.dotnet.psi.resolve.DotNetTypeRef;
import consulo.dotnet.psi.resolve.DotNetTypeResolveResult;
import consulo.language.ast.IElementType;
import consulo.language.ast.TokenSet;
import consulo.language.editor.completion.*;
import consulo.language.editor.completion.lookup.*;
import consulo.language.icon.IconDescriptorUpdaters;
import consulo.language.pattern.StandardPatterns;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.ResolveResult;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.image.ImageEffects;
import consulo.util.collection.ArrayUtil;
import consulo.util.collection.ContainerUtil;
import consulo.util.lang.StringUtil;

import org.jspecify.annotations.Nullable;

import java.util.*;

import static consulo.language.pattern.StandardPatterns.psiElement;

/**
 * @author VISTALL
 * @since 2014-11-23
 */
class CSharpExpressionCompletionContributor {
    private static final TokenSet ourExpressionLiterals = TokenSet.create(
        CSharpTokens.NULL_LITERAL,
        CSharpTokens.FALSE_KEYWORD,
        CSharpTokens.TRUE_KEYWORD,
        CSharpTokens.DEFAULT_KEYWORD,
        CSharpTokens.TYPEOF_KEYWORD,
        CSharpTokens.SIZEOF_KEYWORD,
        CSharpTokens.THIS_KEYWORD,
        CSharpTokens.BASE_KEYWORD,
        CSharpSoftTokens.AWAIT_KEYWORD,
        CSharpTokens.NEW_KEYWORD,
        CSharpTokens.__MAKEREF_KEYWORD,
        CSharpTokens.__REFTYPE_KEYWORD,
        CSharpTokens.__REFVALUE_KEYWORD,
        CSharpSoftTokens.NAMEOF_KEYWORD
    );

    static void extend(CompletionContributor contributor) {
        contributor.extend(CompletionType.BASIC, CSharpPatterns.expressionStart(), new CompletionProvider() {
            @Override
            @RequiredReadAction
            public void addCompletions(final CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
                CSharpReferenceExpressionEx parent = (CSharpReferenceExpressionEx) parameters.getPosition().getParent();
                if (parent.getQualifier() == null
                    && (parent.kind() == CSharpReferenceExpression.ResolveToKind.ANY_MEMBER || parent.kind() == CSharpReferenceExpression.ResolveToKind.EXPRESSION_OR_TYPE_LIKE)) {
                    CSharpCompletionUtil.tokenSetToLookup(
                        result,
                        TokenSet.create(CSharpTokens.DEFAULT_KEYWORD),
                        (t, elementType) -> t,
                        elementType -> CSharpModuleUtil.findLanguageVersion(parent).isAtLeast(CSharpLanguageVersion._7_1)
                    );

                    CSharpCompletionUtil.tokenSetToLookup(
                        result,
                        ourExpressionLiterals,
                        (t, elementType) -> {
                            if (elementType == CSharpTokens.DEFAULT_KEYWORD
                                || elementType == CSharpTokens.TYPEOF_KEYWORD
                                || elementType == CSharpSoftTokens.NAMEOF_KEYWORD
                                || elementType == CSharpTokens.__MAKEREF_KEYWORD
                                || elementType == CSharpTokens.__REFTYPE_KEYWORD
                                || elementType == CSharpTokens.__REFVALUE_KEYWORD
                                || elementType == CSharpTokens.SIZEOF_KEYWORD) {
                                t = t.withTailText("(...)", true);
                                t = t.withInsertHandler(ParenthesesInsertHandler.getInstance(true));
                            }
                            else if (elementType == CSharpTokens.NEW_KEYWORD) {
                                t = t.withInsertHandler(SpaceInsertHandler.INSTANCE);
                            }
                            else if (elementType == CSharpSoftTokens.AWAIT_KEYWORD) {
                                t = t.withInsertHandler(new InsertHandler<>() {
                                    @Override
                                    @RequiredUIAccess
                                    public void handleInsert(InsertionContext context1, LookupElement item) {
                                        CSharpSimpleLikeMethodAsElement methodAsElement = PsiTreeUtil.getParentOfType(
                                            parameters.getOriginalPosition(),
                                            CSharpSimpleLikeMethodAsElement.class
                                        );
                                        if (methodAsElement != null && !methodAsElement.hasModifier(CSharpModifier.ASYNC)) {
                                            DotNetModifierList modifierList = methodAsElement.getModifierList();
                                            assert modifierList != null;
                                            modifierList.addModifier(CSharpModifier.ASYNC);
                                            PsiDocumentManager.getInstance(context1.getProject())
                                                .doPostponedOperationsAndUnblockDocument(context1.getDocument());
                                        }

                                        SpaceInsertHandler.INSTANCE.handleInsert(context1, item);
                                    }
                                });
                            }
                            return t;
                        },
                        elementType -> {
                            if (elementType == CSharpTokens.NEW_KEYWORD) {
                                return context.getSharedContext()
                                    .get(CSharpSuggestInstanceCompletionContributor.ourDefaultNewKeyword) == null;
                            }
                            if (elementType == CSharpTokens.BASE_KEYWORD || elementType == CSharpTokens.THIS_KEYWORD) {
                                DotNetModifierListOwner owner = (DotNetModifierListOwner) PsiTreeUtil.getContextOfType(
                                    parent,
                                    DotNetQualifiedElement.class
                                );
                                if (owner == null || owner.hasModifier(DotNetModifier.STATIC)) {
                                    return false;
                                }
                                return true;
                            }
                            if (elementType == CSharpSoftTokens.AWAIT_KEYWORD) {
                                CSharpSimpleLikeMethodAsElement methodAsElement = PsiTreeUtil.getParentOfType(
                                    parameters.getOriginalPosition(),
                                    CSharpSimpleLikeMethodAsElement.class
                                );

                                if (methodAsElement == null
                                    || methodAsElement instanceof DotNetMethodDeclaration decl && DotNetRunUtil.isEntryPoint(decl)) {
                                    return false;
                                }

                                return CSharpModuleUtil.findLanguageVersion(parent).isAtLeast(CSharpLanguageVersion._4_0);
                            }
                            if (elementType == CSharpSoftTokens.NAMEOF_KEYWORD) {
                                return CSharpModuleUtil.findLanguageVersion(parent).isAtLeast(CSharpLanguageVersion._6_0);
                            }
                            return true;
                        }
                    );
                }
            }
        });

        contributor.extend(CompletionType.BASIC, CSharpPatterns.expressionStart(), new CompletionProvider() {
            @Override
            @RequiredReadAction
            public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
                List<ExpectedTypeInfo> expectedTypeInfos = CSharpInheritCompletionWeigher.getExpectedTypeInfosForExpression(
                    parameters,
                    context
                );

                for (ExpectedTypeInfo expectedTypeInfo : expectedTypeInfos) {
                    if (expectedTypeInfo.getTypeRef() instanceof CSharpRefTypeRef refTypeRef) {
                        CSharpRefTypeRef.Type type = refTypeRef.getType();

                        IElementType elementType = switch (type) {
                            case out -> CSharpTokens.OUT_KEYWORD;
                            case ref -> CSharpTokens.REF_KEYWORD;
                        };

                        CSharpCompletionUtil.elementToLookup(
                            result,
                            elementType,
                            (lookupElementBuilder, iElementType) -> {
                                lookupElementBuilder = lookupElementBuilder.withInsertHandler(SpaceInsertHandler.INSTANCE);
                                return lookupElementBuilder;
                            },
                            null
                        );
                    }
                }
            }
        });

        contributor.extend(
            CompletionType.BASIC,
            CSharpPatterns.expressionStart().withSuperParent(2, CSharpCallArgument.class),
            new CompletionProvider() {
                @Override
                @RequiredReadAction
                public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
                    CSharpReferenceExpression referenceExpression = (CSharpReferenceExpression) parameters.getPosition().getParent();
                    if (referenceExpression.getQualifier() != null) {
                        return;
                    }

                    CSharpCallArgument callArgument = (CSharpCallArgument) referenceExpression.getParent();
                    if (callArgument instanceof CSharpNamedCallArgument) {
                        return;
                    }

                    CSharpCallArgumentListOwner argumentListOwner =
                        PsiTreeUtil.getParentOfType(referenceExpression, CSharpCallArgumentListOwner.class);

                    assert argumentListOwner != null;
                    ResolveResult[] resolveResults = argumentListOwner.multiResolve(false);

                    boolean visitedNotNamed = false;
                    Set<String> alreadyDeclared = new HashSet<>(5);
                    CSharpCallArgument[] callArguments = argumentListOwner.getCallArguments();
                    for (CSharpCallArgument c : callArguments) {
                        if (c == callArgument) {
                            continue;
                        }
                        if (c instanceof CSharpNamedCallArgument namedCallArgument) {
                            alreadyDeclared.add(namedCallArgument.getName());
                        }
                        else {
                            visitedNotNamed = true;
                        }
                    }
                    int thisCallArgumentPosition = visitedNotNamed ? ArrayUtil.indexOf(callArguments, callArgument) : -1;

                    Set<String> wantToCompleteParameters = new HashSet<>();
                    for (ResolveResult resolveResult : resolveResults) {
                        PsiElement element = resolveResult.getElement();
                        if (element instanceof CSharpSimpleLikeMethodAsElement) {
                            CSharpSimpleParameterInfo[] parameterInfos = ((CSharpSimpleLikeMethodAsElement) element).getParameterInfos();

                            if (thisCallArgumentPosition != -1) {
                                if (parameterInfos.length > thisCallArgumentPosition) {
                                    for (int i = thisCallArgumentPosition; i < parameterInfos.length; i++) {
                                        CSharpSimpleParameterInfo parameterInfo = parameterInfos[i];
                                        ContainerUtil.addIfNotNull(wantToCompleteParameters, parameterInfo.getName());
                                    }
                                }
                            }
                            else {
                                for (CSharpSimpleParameterInfo parameterInfo : parameterInfos) {
                                    ContainerUtil.addIfNotNull(wantToCompleteParameters, parameterInfo.getName());
                                }
                            }
                        }
                    }

                    wantToCompleteParameters.removeAll(alreadyDeclared);

                    for (String wantToCompleteParameter : wantToCompleteParameters) {
                        LookupElementBuilder builder = LookupElementBuilder.create(wantToCompleteParameter + ": ");
                        builder = builder.withTailText("<expression>", true);
                        builder = builder.withIcon(ImageEffects.transparent(PlatformIconGroup.nodesParameter()));

                        CSharpCompletionSorting.force(builder, CSharpCompletionSorting.KindSorter.Type.parameterInCall);
                        result.accept(builder);
                    }
                }
            }
        );

        contributor.extend(CompletionType.BASIC, CSharpPatterns.expressionStart(), new CompletionProvider() {
            @Override
            @RequiredReadAction
            public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
                CSharpReferenceExpressionEx expression = (CSharpReferenceExpressionEx) parameters.getPosition().getParent();

                CSharpReferenceExpression.ResolveToKind kind = expression.kind();
                if (needRemapToAnyResolving(kind, expression)) {
                    kind = CSharpReferenceExpression.ResolveToKind.ANY_MEMBER;
                }

                if (kind == CSharpReferenceExpression.ResolveToKind.CONSTRUCTOR) {
                    kind = CSharpReferenceExpression.ResolveToKind.TYPE_LIKE;
                }

                CSharpTypeDeclaration contextType = getContextType(expression);

                List<ExpectedTypeInfo> expectedTypeRefs =
                    CSharpInheritCompletionWeigher.getExpectedTypeInfosForExpression(parameters, context);
                for (ExpectedTypeInfo expectedTypeRef : expectedTypeRefs) {
                    PsiElement element = expectedTypeRef.getTypeRef().resolve().getElement();
                    if (element instanceof CSharpTypeDeclaration typeDecl && typeDecl.isEnum() && !typeDecl.isEquivalentTo(contextType)) {
                        DotNetExpression qualifier = expression.getQualifier();
                        if (qualifier != null) {
                            continue;
                        }

                        DotNetNamedElement[] members = typeDecl.getMembers();
                        for (DotNetNamedElement member : members) {
                            if (member instanceof CSharpEnumConstantDeclaration) {
                                String name = member.getName();
                                if (name == null) {
                                    continue;
                                }
                                LookupElementBuilder builder = LookupElementBuilder.create(
                                    member,
                                    typeDecl.getName() + "." + name
                                );
                                builder = builder.withIcon(IconDescriptorUpdaters.getIcon(member, 0));
                                builder = builder.withTypeText(typeDecl.getPresentableParentQName());
                                builder = builder.withLookupString(name);
                                CSharpCompletionSorting.force(builder, CSharpCompletionSorting.KindSorter.Type.constants);
                                result.addElement(builder);
                            }
                        }
                    }
                }

                CSharpNewExpression newExpression = getNewExpression(expression);

                CSharpCallArgumentListOwner callArgumentListOwner = CSharpReferenceExpressionImplUtil.findCallArgumentListOwner(
                    kind,
                    expression
                );
                CSharpReferenceExpressionImplUtil.collectResults(
                    new CSharpResolveOptions(kind, null, expression, callArgumentListOwner, true, true),
                    resolveResult -> {
                        ProgressManager.checkCanceled();

                        PsiElement element = resolveResult.getElement();
                        if (element == null) {
                            return true;
                        }

                        DotNetGenericExtractor extractor = DotNetGenericExtractor.EMPTY;
                        if (newExpression != null && CSharpPsiUtilImpl.isTypeLikeElement(element)) {
                            if (element instanceof CSharpTypeDeclaration typeDecl && typeDecl.hasModifier(DotNetModifier.ABSTRACT)) {
                                return true;
                            }

                            if (!expectedTypeRefs.isEmpty()) {
                                for (ExpectedTypeInfo newExpectedTypeRef : expectedTypeRefs) {
                                    DotNetTypeResolveResult expectedTypeResult = newExpectedTypeRef.getTypeRef().resolve();

                                    PsiElement expectedTypeResultElement = expectedTypeResult.getElement();
                                    if (expectedTypeResult instanceof CSharpLambdaResolveResult) {
                                        expectedTypeResultElement = ((CSharpLambdaResolveResult) expectedTypeResult).getTarget();
                                    }

                                    if (element instanceof CSharpTypeDeclaration && expectedTypeResultElement instanceof CSharpTypeDeclaration) {
                                        DotNetGenericParameter[] genericParameters = ((CSharpTypeDeclaration) element).getGenericParameters();

                                        Map<DotNetGenericParameter, DotNetTypeRef> map = new HashMap<>(genericParameters.length);
                                        resolveGenericParameterValues(
                                            (CSharpTypeDeclaration) element,
                                            (DotNetTypeDeclaration) expectedTypeResultElement,
                                            expectedTypeResult.getGenericExtractor(),
                                            map,
                                            expression
                                        );

                                        if (!map.isEmpty()) {
                                            extractor = CSharpGenericExtractor.create(map);
                                        }
                                    }
                                    else if (element instanceof CSharpMethodDeclaration && element.isEquivalentTo(expectedTypeResultElement)) {
                                        extractor = expectedTypeResult.getGenericExtractor();
                                    }
                                }
                            }
                        }

                        LookupElement lookupElement =
                            CSharpLookupElementBuilder.buildLookupElementWithContextType(element, contextType, extractor, expression);
                        if (lookupElement == null) {
                            return true;
                        }

                        if (element instanceof DotNetGenericParameter && expression.getParent() instanceof CSharpGenericConstraint && lookupElement instanceof LookupElementBuilder) {
                            lookupElement = ((LookupElementBuilder) lookupElement).withInsertHandler(new CSharpTailInsertHandler(TailType.COND_EXPR_COLON));
                        }

                        if (element instanceof CSharpMethodDeclaration methodDecl && !methodDecl.isDelegate()) {
                            DotNetTypeRef typeOfElement = methodDecl.getReturnTypeRef();

                            for (ExpectedTypeInfo expectedTypeInfo : expectedTypeRefs) {
                                if (expectedTypeInfo.getTypeProvider() == element) {
                                    continue;
                                }

                                if (!CSharpTypeUtil.isInheritable(expectedTypeInfo.getTypeRef(), typeOfElement)
                                    && expectedTypeInfo.getTypeRef().resolve() instanceof CSharpLambdaResolveResult
                                    && CSharpTypeUtil.isInheritable(expectedTypeInfo.getTypeRef(), new CSharpLambdaTypeRef(methodDecl))) {
                                    result.accept(buildForMethodReference(methodDecl, contextType, expression));
                                    return true;
                                }
                            }
                        }

                        if (element instanceof CSharpIndexMethodDeclaration) {
                            lookupElement = PrioritizedLookupElement.withPriority(lookupElement, 1);
                        }
                        result.accept(lookupElement);
                        return true;
                    }
                );
            }

            @RequiredReadAction
            private CSharpTypeDeclaration getContextType(CSharpReferenceExpression referenceExpression) {
                PsiElement qualifier = referenceExpression.getQualifier();
                if (qualifier != null) {
                    PsiElement element = ((DotNetExpression) qualifier).toTypeRef(true).resolve().getElement();
                    return element instanceof CSharpTypeDeclaration ? (CSharpTypeDeclaration) element : null;
                }
                else {
                    return PsiTreeUtil.getContextOfType(referenceExpression, CSharpTypeDeclaration.class);
                }
            }
        });

        contributor.extend(CompletionType.BASIC, StandardPatterns.psiElement(), new CompletionProvider() {
            @RequiredReadAction
            @Override
            public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
                if (isCorrectPosition(parameters.getPosition())) {
                    TokenSet set = TokenSet.create(CSharpTokens.AS_KEYWORD, CSharpTokens.IS_KEYWORD);
                    CSharpCompletionUtil.tokenSetToLookup(result, set, (lookupElementBuilder, iElementType) ->
                    {
                        lookupElementBuilder = lookupElementBuilder.withInsertHandler(SpaceInsertHandler.INSTANCE);
                        return lookupElementBuilder;
                    }, null);
                }
            }

            @RequiredReadAction
            private boolean isCorrectPosition(PsiElement position) {
                PsiElement prev = PsiTreeUtil.prevVisibleLeaf(position);
                if (prev == null) {
                    return false;
                }

                PsiElement parent = position.getParent();
                if (parent instanceof CSharpIdentifier && parent.getParent() instanceof DotNetVariable) {
                    return false;
                }

                PsiElement expr = PsiTreeUtil.getParentOfType(prev, DotNetExpression.class);
                if (expr != null && expr.getTextRange().getEndOffset() == prev.getTextRange().getEndOffset()) {
                    return true;
                }
                return false;
            }
        });

        contributor.extend(
            CompletionType.BASIC,
            psiElement(CSharpTokens.IDENTIFIER)
                .withParent(CSharpReferenceExpression.class)
                .withSuperParent(2, CSharpArrayInitializerImpl.class)
                .withSuperParent(3, CSharpNewExpressionImpl.class),
            new CompletionProvider() {
                @Override
                @RequiredReadAction
                public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
                    CSharpReferenceExpressionEx expression = (CSharpReferenceExpressionEx) parameters.getPosition().getParent();

                    CSharpArrayInitializerImpl arrayInitializationExpression = PsiTreeUtil.getParentOfType(
                        expression,
                        CSharpArrayInitializerImpl.class
                    );

                    assert arrayInitializationExpression != null;
                    CSharpArrayInitializerValue[] arrayInitializerValues = arrayInitializationExpression.getValues();
                    if (arrayInitializerValues.length != 1
                        || !(arrayInitializerValues[0] instanceof CSharpArrayInitializerSingleValueImpl arrayInitializerSingleValue)
                        || arrayInitializerSingleValue.getArgumentExpression() != expression) {
                        return;
                    }

                    CSharpResolveOptions options = CSharpResolveOptions.build().element(expression).resolveFromParent();
                    options.kind(CSharpReferenceExpression.ResolveToKind.FIELD_OR_PROPERTY);
                    options.completion(CSharpContextUtil.ContextType.INSTANCE);

                    CSharpReferenceExpressionImplUtil.collectResults(
                        options,
                        resolveResult -> {
                            ProgressManager.checkCanceled();

                            PsiElement element = resolveResult.getElement();
                            if (element == null) {
                                return true;
                            }
                            LookupElementBuilder lookupElementBuilder =
                                CSharpLookupElementBuilder.createLookupElementBuilder(element, DotNetGenericExtractor.EMPTY, expression);
                            if (lookupElementBuilder != null) {
                                lookupElementBuilder = lookupElementBuilder.withTailText(" = ", true);
                                lookupElementBuilder = lookupElementBuilder.withInsertHandler((context12, item) -> {
                                    if (context12.getCompletionChar() != '=') {
                                        Editor editor = context12.getEditor();
                                        int offset = context12.getTailOffset();
                                        TailType.insertChar(editor, offset, ' ');
                                        TailType.insertChar(editor, offset + 1, '=');
                                        TailType.insertChar(editor, offset + 2, ' ');
                                        editor.getCaretModel().moveToOffset(offset + 3);
                                    }
                                });

                                if (CSharpPsiUtilImpl.isTypeLikeElement(element)) {
                                    result.accept(CSharpTypeLikeLookupElement.create(
                                        lookupElementBuilder,
                                        DotNetGenericExtractor.EMPTY,
                                        expression
                                    ));
                                }
                                else {
                                    result.accept(lookupElementBuilder);
                                }
                            }
                            return true;
                        }
                    );
                }
            }
        );

        contributor.extend(CompletionType.BASIC, CSharpPatterns.expressionStart(), new CompletionProvider() {
            @Override
            @RequiredReadAction
            public void addCompletions(
                CompletionParameters completionParameters,
                ProcessingContext processingContext,
                CompletionResultSet completionResultSet
            ) {
                CSharpCodeGenerationSettings codeGenerationSettings =
                    CSharpCodeGenerationSettings.getInstance(completionParameters.getPosition().getProject());
                if (!codeGenerationSettings.USE_LANGUAGE_DATA_TYPES) {
                    return;
                }

                CSharpReferenceExpression parent = (CSharpReferenceExpression) completionParameters.getPosition().getParent();
                if (parent.getQualifier() != null) {
                    return;
                }

                CSharpReferenceExpression.ResolveToKind kind = parent.kind();
                if (kind == CSharpReferenceExpression.ResolveToKind.TYPE_LIKE) {
                    DotNetType type = PsiTreeUtil.getParentOfType(parent, DotNetType.class);
                    if (type != null) {
                        // disable native type completion, because they don't extend System.Exception
                        if (type.getParent() instanceof CSharpLocalVariable
                            && type.getParent().getParent() instanceof CSharpCatchStatementImpl) {
                            return;
                        }

                        if (type.getParent() instanceof CSharpNewExpression) {
                            return;
                        }
                    }
                }

                if (kind == CSharpReferenceExpression.ResolveToKind.TYPE_LIKE
                    || kind == CSharpReferenceExpression.ResolveToKind.EXPRESSION_OR_TYPE_LIKE
                    || kind == CSharpReferenceExpression.ResolveToKind.ANY_MEMBER) {
                    CSharpCompletionUtil.tokenSetToLookup(
                        completionResultSet,
                        CSharpTokenSets.NATIVE_TYPES,
                        (lookupElementBuilder, elementType) -> {
                            if (elementType == CSharpTokens.VOID_KEYWORD) {
                                DotNetType userType = PsiTreeUtil.getParentOfType(parent, DotNetType.class);
                                if (userType == null) {
                                    return lookupElementBuilder;
                                }
                                PsiElement userTypeParent = userType.getParent();
                                if (userTypeParent instanceof CSharpTypeOfExpressionImpl) {
                                    return lookupElementBuilder;
                                }
                                return lookupElementBuilder.withInsertHandler(SpaceInsertHandler.INSTANCE);
                            }
                            return lookupElementBuilder;
                        },
                        elementType -> {
                            if (elementType == CSharpTokens.EXPLICIT_KEYWORD || elementType == CSharpTokens.IMPLICIT_KEYWORD) {
                                PsiElement invalidParent = PsiTreeUtil.getParentOfType(
                                    parent,
                                    DotNetStatement.class,
                                    DotNetParameterList.class
                                );
                                return invalidParent == null;
                            }
                            else if (elementType == CSharpTokens.VOID_KEYWORD) {
                                DotNetType userType = PsiTreeUtil.getParentOfType(parent, DotNetType.class);
                                if (userType == null) {
                                    return false;
                                }
                                PsiElement userTypeParent = userType.getParent();
                                if (userTypeParent instanceof DotNetLikeMethodDeclaration) {
                                    DotNetLikeMethodDeclaration methodDeclaration = (DotNetLikeMethodDeclaration) userType.getParent();
                                    return methodDeclaration.getReturnType() == userType;
                                }
                                else if (userTypeParent instanceof DotNetFieldDeclaration) {
                                    DotNetFieldDeclaration fieldDeclaration = (DotNetFieldDeclaration) userTypeParent;
                                    if (fieldDeclaration.isConstant() || fieldDeclaration.getInitializer() != null) {
                                        return false;
                                    }
                                    return fieldDeclaration.getType() == userType;
                                }
                                else if (userTypeParent instanceof CSharpTypeOfExpressionImpl) {
                                    return true;
                                }
                                return false;
                            }
                            else if (elementType == CSharpTokens.__ARGLIST_KEYWORD) {
                                DotNetParameter parameter = PsiTreeUtil.getParentOfType(parent, DotNetParameter.class);
                                return parameter != null;
                            }
                            else if (elementType == CSharpSoftTokens.VAR_KEYWORD) {
                                if (PsiTreeUtil.getParentOfType(parent, DotNetStatement.class) == null) {
                                    return false;
                                }
                                if (!CSharpModuleUtil.findLanguageVersion(parent).isAtLeast(CSharpLanguageVersion._2_0)) {
                                    return false;
                                }
                            }
                            return true;
                        }
                    );
                }
            }
        });
    }

    private static boolean needRemapToAnyResolving(CSharpReferenceExpression.ResolveToKind kind, CSharpReferenceExpression expression) {
        if (kind == CSharpReferenceExpression.ResolveToKind.PARAMETER || kind == CSharpReferenceExpression.ResolveToKind.PARAMETER_FROM_PARENT) {
            return false;
        }
        if (kind == CSharpReferenceExpression.ResolveToKind.TYPE_LIKE && expression.getParent() instanceof CSharpUserType userType) {
            PsiElement nextParent = userType.getParent();
            if (nextParent instanceof CSharpIsExpressionImpl
                || nextParent instanceof CSharpAsExpressionImpl
                || nextParent instanceof CSharpNewExpression
                || nextParent instanceof CSharpTypeOfExpressionImpl
                || nextParent instanceof CSharpSizeOfExpressionImpl
                || nextParent instanceof CSharpTypeCastExpressionImpl
                || nextParent instanceof CSharpLocalVariable && nextParent.getParent() instanceof CSharpCatchStatementImpl) {
                return false;
            }
        }
        if (kind != CSharpReferenceExpression.ResolveToKind.LABEL
            && kind != CSharpReferenceExpression.ResolveToKind.QUALIFIED_NAMESPACE
            && kind != CSharpReferenceExpression.ResolveToKind.FIELD_OR_PROPERTY
            && kind != CSharpReferenceExpression.ResolveToKind.SOFT_QUALIFIED_NAMESPACE) {
            if (PsiTreeUtil.getParentOfType(expression, DotNetStatement.class) != null) {
                return true;
            }
        }
        return false;
    }

    @RequiredReadAction
    private static LookupElement buildForMethodReference(
        CSharpMethodDeclaration methodDeclaration,
        CSharpTypeDeclaration contextType,
        final CSharpReferenceExpressionEx expression
    ) {
        LookupElementBuilder builder = LookupElementBuilder.create(methodDeclaration.getName());
        builder = builder.withIcon(PlatformIconGroup.nodesMethodreference());

        DotNetTypeRef[] parameterTypes = methodDeclaration.getParameterTypeRefs();

        String genericText = DotNetElementPresentationUtil.formatGenericParameters(methodDeclaration);

        String parameterText = genericText + "(" + StringUtil.join(
            parameterTypes,
            parameter -> CSharpTypeRefPresentationUtil.buildShortText(parameter),
            ", "
        ) + ")";

        if (CSharpMethodImplUtil.isExtensionWrapper(methodDeclaration)) {
            builder = builder.withItemTextUnderlined(true);
        }
        builder = builder.withTypeText(CSharpTypeRefPresentationUtil.buildShortText(methodDeclaration.getReturnTypeRef()), true);
        builder = builder.withTailText(parameterText, true);
        if (DotNetAttributeUtil.hasAttribute(methodDeclaration, DotNetTypes.System.ObsoleteAttribute)) {
            builder = builder.withStrikeoutness(true);
            builder.putCopyableUserData(CSharpLookupElementBuilder.OBSOLETE_FLAG, Boolean.TRUE);
        }
        builder = builder.withInsertHandler(new InsertHandler<>() {
            @Override
            @RequiredWriteAction
            public void handleInsert(InsertionContext context, LookupElement item) {
                char completionChar = context.getCompletionChar();
                switch (completionChar) {
                    case ',':
                        if (expression != null && expression.getParent() instanceof CSharpCallArgument) {
                            context.setAddCompletionChar(false);
                            CommaTailType.INSTANCE.processTail(context.getEditor(), context.getTailOffset());
                        }
                        break;
                }
            }
        });

        if (contextType != null && contextType.isEquivalentTo(methodDeclaration.getParent())) {
            builder = builder.bold();
        }

        CSharpCompletionSorting.force(builder, CSharpCompletionSorting.KindSorter.Type.method);
        return builder;
    }

    @RequiredReadAction
    private static void resolveGenericParameterValues(
        CSharpTypeDeclaration targetType,
        DotNetTypeDeclaration expectedType,
        DotNetGenericExtractor expectedGenericExtractor,
        Map<DotNetGenericParameter, DotNetTypeRef> map,
        PsiElement scope
    ) {
        if (targetType.isEquivalentTo(expectedType)) {
            for (DotNetGenericParameter genericParameter : targetType.getGenericParameters()) {
                DotNetTypeRef typeRef = map.get(genericParameter);
                if (typeRef == null) {
                    map.put(genericParameter, expectedGenericExtractor.extract(genericParameter));
                }
            }
            return;
        }

        DotNetTypeRef[] extendTypeRefs = targetType.getExtendTypeRefs();

        for (DotNetTypeRef extendTypeRef : extendTypeRefs) {
            DotNetTypeResolveResult typeResolveResult = extendTypeRef.resolve();

            PsiElement element = typeResolveResult.getElement();
            if (element instanceof DotNetTypeDeclaration && element.isEquivalentTo(expectedType)) {
                DotNetGenericExtractor genericExtractor = typeResolveResult.getGenericExtractor();
                for (DotNetGenericParameter genericParameter : ((DotNetTypeDeclaration) element).getGenericParameters()) {
                    DotNetTypeRef tempTypeRef = genericExtractor.extract(genericParameter);
                    PsiElement tempElement = tempTypeRef == null ? null : tempTypeRef.resolve().getElement();
                    if (tempElement != null) {
                        for (DotNetGenericParameter targetParameter : targetType.getGenericParameters()) {
                            if (targetParameter.isEquivalentTo(tempElement)) {
                                DotNetTypeRef typeRef = map.get(targetParameter);
                                if (typeRef == null) {
                                    map.put(targetParameter, expectedGenericExtractor.extract(genericParameter));
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Nullable
    public static CSharpNewExpression getNewExpression(PsiElement expression) {
        if (expression.getParent() instanceof CSharpUserType userType && userType.getParent() instanceof CSharpNewExpression newExpr) {
            return newExpr;
        }

        return null;
    }
}
