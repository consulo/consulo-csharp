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
package consulo.csharp.impl.ide.actions.generate;

import consulo.annotation.access.RequiredReadAction;
import consulo.codeEditor.Editor;
import consulo.csharp.impl.ide.actions.generate.memberChoose.CSharpMemberChooseObject;
import consulo.csharp.impl.ide.actions.generate.memberChoose.MethodChooseMember;
import consulo.csharp.impl.ide.actions.generate.memberChoose.XAccessorOwnerChooseMember;
import consulo.csharp.impl.ide.completion.expected.ExpectedUsingInfo;
import consulo.csharp.lang.CSharpLanguage;
import consulo.csharp.lang.impl.psi.CSharpFileFactory;
import consulo.csharp.lang.psi.*;
import consulo.dotnet.psi.DotNetNamedElement;
import consulo.language.Language;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.editor.WriteCommandAction;
import consulo.language.editor.action.LanguageCodeInsightActionHandler;
import consulo.language.editor.generation.ClassMember;
import consulo.language.editor.generation.MemberChooserBuilder;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiParserFacade;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.util.collection.ContainerUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * @author VISTALL
 * @since 2014-12-16
 */
public abstract class GenerateImplementOrOverrideMemberHandler implements LanguageCodeInsightActionHandler {
    @Override
    public Language getLanguage() {
        return CSharpLanguage.INSTANCE;
    }

    @Override
    @RequiredUIAccess
    public void invoke(Project project, Editor editor, PsiFile file) {
        CSharpTypeDeclaration typeDeclaration = CSharpGenerateAction.findTypeDeclaration(editor, file);
        if (typeDeclaration == null) {
            return;
        }

        Collection<? extends PsiElement> psiElements = getItems(typeDeclaration);
        if (psiElements.isEmpty()) {
            return;
        }

        boolean canGenerateBlock = !typeDeclaration.isInterface();
        List<CSharpMemberChooseObject> memberChooseObjects = new ArrayList<>(psiElements.size());
        @RequiredReadAction
        BiConsumer<PsiElement, StringBuilder> returnAppender =
            (element, builder) -> appendReturnStatement(builder, element);
        @RequiredReadAction
        BiConsumer<PsiElement, StringBuilder> additionalModifiersAppender =
            (element, builder) -> appendAdditionalModifiers(builder, element);

        for (PsiElement psiElement : psiElements) {
            if (psiElement instanceof CSharpMethodDeclaration) {
                memberChooseObjects.add(new MethodChooseMember(
                    (CSharpMethodDeclaration) psiElement,
                    additionalModifiersAppender,
                    returnAppender,
                    canGenerateBlock
                ));
            }
            else if (psiElement instanceof CSharpPropertyDeclaration || psiElement instanceof CSharpIndexMethodDeclaration) {
                memberChooseObjects.add(new XAccessorOwnerChooseMember(
                    (CSharpXAccessorOwner) psiElement,
                    additionalModifiersAppender,
                    returnAppender,
                    canGenerateBlock
                ));
            }
        }

        MemberChooserBuilder<CSharpMemberChooseObject<?>> builder =
            MemberChooserBuilder.create(ContainerUtil.toArray(memberChooseObjects, CSharpMemberChooseObject.ARRAY_FACTORY));
        builder.withTitle(getTitle());
        builder.withMultipleSelection();

        builder.showAsync(
            project,
            dataHolder -> {
                List<ClassMember> list = dataHolder.getUserData(ClassMember.KEY_OF_LIST);

                for (ClassMember selectedElement : list) {
                    generateMember(typeDeclaration, editor, file, (CSharpMemberChooseObject<?>) selectedElement);
                }
            }
        );
    }

    public abstract LocalizeValue getTitle();

    @RequiredReadAction
    public abstract void appendAdditionalModifiers(StringBuilder builder, PsiElement item);

    @RequiredReadAction
    public abstract void appendReturnStatement(StringBuilder builder, PsiElement item);

    @RequiredReadAction
    public abstract Collection<? extends PsiElement> getItems(CSharpTypeDeclaration typeDeclaration);

    @RequiredReadAction
    private static void generateMember(
        final CSharpTypeDeclaration typeDeclaration,
        final Editor editor,
        final PsiFile file,
        CSharpMemberChooseObject<?> chooseMember
    ) {
        String text = chooseMember.getText();

        final DotNetNamedElement namedElement = CSharpFileFactory.createMember(typeDeclaration.getProject(), text);

        int offset = editor.getCaretModel().getOffset();
        PsiElement elementAt = file.findElementAt(offset);
        assert elementAt != null;

        PsiElement brace = typeDeclaration.getLeftBrace();
        if (brace != null && brace.getTextOffset() > offset) {
            elementAt = file.findElementAt(brace.getTextOffset() + 1);
        }

        ExpectedUsingInfo expectedUsingInfo = chooseMember.getExpectedUsingInfo();

        final PsiElement temp = elementAt;
        new WriteCommandAction.Simple<>(file.getProject(), file) {
            @Override
            protected void run() throws Throwable {
                final PsiElement psiElement = typeDeclaration.addAfter(namedElement, temp);

                typeDeclaration.addAfter(PsiParserFacade.SERVICE.getInstance(file.getProject()).createWhiteSpaceFromText("\n"), psiElement);

                if (expectedUsingInfo != null) {
                    expectedUsingInfo.insertUsingBefore(typeDeclaration);
                }

                PsiDocumentManager documentManager = PsiDocumentManager.getInstance(getProject());

                documentManager.doPostponedOperationsAndUnblockDocument(editor.getDocument());

                documentManager.commitDocument(editor.getDocument());

                CodeStyleManager.getInstance(getProject()).reformat(psiElement);
            }
        }.execute();
    }

    @Override
    public boolean startInWriteAction() {
        return false;
    }

    @Override
    @RequiredReadAction
    public boolean isValidFor(Editor editor, PsiFile file) {
        CSharpTypeDeclaration typeDeclaration = CSharpGenerateAction.findTypeDeclaration(editor, file);
        return typeDeclaration != null && !getItems(typeDeclaration).isEmpty();
    }
}
