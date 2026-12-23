/*
 * Copyright 2013-2019 consulo.io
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
import consulo.csharp.lang.impl.psi.CSharpRecursiveElementVisitor;
import consulo.csharp.lang.psi.CSharpNamespaceDeclaration;
import consulo.csharp.lang.psi.CSharpTypeDeclaration;
import consulo.dotnet.psi.DotNetNamedElement;
import consulo.dotnet.psi.resolve.DotNetNamespaceAsElement;
import consulo.dotnet.psi.resolve.DotNetPsiSearcher;
import consulo.language.editor.refactoring.RefactoringSettings;
import consulo.language.editor.refactoring.localize.RefactoringLocalize;
import consulo.language.editor.refactoring.move.MoveCallback;
import consulo.language.editor.refactoring.move.fileOrDirectory.MoveFilesOrDirectoriesDialog;
import consulo.language.editor.refactoring.move.fileOrDirectory.MoveFilesOrDirectoriesUtil;
import consulo.language.editor.refactoring.util.CommonRefactoringUtil;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileSystemItem;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.util.IncorrectOperationException;
import consulo.localize.LocalizeValue;
import consulo.logging.Logger;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.util.lang.Couple;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * @author VISTALL
 * @since 2019-07-20
 */
public class CSharpMoveClassesUtil {
    private static final Logger LOG = Logger.getInstance(CSharpMoveClassesUtil.class);

    @RequiredUIAccess
    public static void doMove(Project project, PsiElement[] elements, PsiElement[] targetElement, MoveCallback moveCallback) {
        doMove(
            project,
            elements,
            targetElement,
            moveCallback,
            oldElements -> {
                PsiElement[] newElements = new PsiElement[oldElements.length];

                for (int i = 0; i < oldElements.length; i++) {
                    PsiElement oldElement = oldElements[i];
                    if (oldElement instanceof CSharpTypeDeclaration) {
                        newElements[i] = oldElement.getContainingFile();
                    }
                    else {
                        newElements[i] = oldElement;
                    }
                }

                return newElements;
            }
        );
    }

    @RequiredUIAccess
    public static void doMove(
        Project project,
        PsiElement[] elements,
        PsiElement[] targetElement,
        MoveCallback moveCallback,
        Function<PsiElement[], PsiElement[]> adjustElements
    ) {
        MoveFilesOrDirectoriesUtil.resolveToDirectoryAsync(project, targetElement[0]).whenComplete((targetDirectory, error) -> {
            if (error != null) {
                LOG.error(error);
                return;
            }
            if (targetElement[0] != null && targetDirectory == null) {
                return;
            }
            showMoveDialog(project, elements, targetElement, moveCallback, adjustElements, targetDirectory);
        });
    }

    @RequiredUIAccess
    private static void showMoveDialog(
        Project project,
        PsiElement[] elements,
        PsiElement[] targetElement,
        MoveCallback moveCallback,
        @Nullable Function<PsiElement[], PsiElement[]> adjustElements,
        @Nullable PsiDirectory targetDirectory
    ) {
        PsiElement[] newElements = adjustElements != null ? adjustElements.apply(elements) : elements;

        PsiDirectory initialTargetDirectory = MoveFilesOrDirectoriesUtil.getInitialTargetDirectory(targetDirectory, elements);

        new MoveFilesOrDirectoriesDialog(project, newElements, initialTargetDirectory) {
            @Override
            @RequiredUIAccess
            protected void performMove(PsiDirectory targetDirectory1) {
                moveToDirectory(project, elements, newElements, targetDirectory1, targetElement, moveCallback, this::closeOKAction);
            }
        }.showAsync();
    }

    @RequiredUIAccess
    private static void moveToDirectory(
        Project project,
        PsiElement[] elements,
        PsiElement[] newElements,
        PsiDirectory targetDirectory1,
        PsiElement[] targetElement,
        MoveCallback moveCallback,
        Runnable callback
    ) {
        Collection<PsiElement> toCheck = new ArrayList<>();
        toCheck.add(targetDirectory1);
        for (PsiElement e : newElements) {
            toCheck.add(e instanceof PsiFileSystemItem && e.getParent() != null ? e.getParent() : e);
        }
        if (!CommonRefactoringUtil.checkReadOnlyStatus(project, toCheck, false)) {
            return;
        }

        targetElement[0] = targetDirectory1;

        int[] choice = elements.length > 1 || elements[0] instanceof PsiDirectory ? new int[]{-1} : null;
        List<PsiElement> els = new ArrayList<>();
        Iterator<PsiElement> toMove = Arrays.asList(newElements).iterator();
        collectElementsToMove(project, toMove, targetDirectory1, choice, els).whenComplete((collected, error) -> {
            if (error != null) {
                LOG.error(error);
                return;
            }
            if (!Boolean.TRUE.equals(collected)) {
                return;
            }
            if (els.isEmpty()) {
                callback.run();
                return;
            }
            new CSharpClassesMoveProcessor(
                project,
                els.toArray(PsiElement[]::new),
                targetDirectory1,
                RefactoringSettings.getInstance().MOVE_SEARCH_FOR_REFERENCES_FOR_FILE,
                false,
                false,
                moveCallback,
                callback
            ).run();
        });
    }

    /**
     * Collects the elements to move, asking about each file whose name is already taken in the target directory.
     *
     * @return {@code false} when an element cannot be moved there, after the error is shown
     */
    @RequiredUIAccess
    private static CompletableFuture<Boolean> collectElementsToMove(
        Project project,
        Iterator<PsiElement> elements,
        PsiDirectory targetDirectory,
        int @Nullable [] choice,
        List<PsiElement> collected
    ) {
        while (elements.hasNext()) {
            PsiElement psiElement = elements.next();
            CompletableFuture<Boolean> skip = psiElement instanceof PsiFile file
                ? CommonRefactoringUtil.checkFileExistAsync(
                    targetDirectory,
                    choice,
                    file,
                    file.getName(),
                    RefactoringLocalize.commandNameMove()
                )
                : CompletableFuture.completedFuture(Boolean.FALSE);
            if (!skip.isDone() || skip.isCompletedExceptionally()) {
                return skip.thenCompose(skipped -> {
                    if (!addElementToMove(project, psiElement, targetDirectory, skipped, collected)) {
                        return CompletableFuture.completedFuture(Boolean.FALSE);
                    }
                    return collectElementsToMove(project, elements, targetDirectory, choice, collected);
                });
            }
            if (!addElementToMove(project, psiElement, targetDirectory, skip.join(), collected)) {
                return CompletableFuture.completedFuture(Boolean.FALSE);
            }
        }
        return CompletableFuture.completedFuture(Boolean.TRUE);
    }

    @RequiredUIAccess
    private static boolean addElementToMove(
        Project project,
        PsiElement psiElement,
        PsiDirectory targetDirectory,
        boolean skipped,
        List<PsiElement> collected
    ) {
        if (skipped) {
            return true;
        }
        try {
            MoveFilesOrDirectoriesUtil.checkMove(psiElement, targetDirectory);
        }
        catch (IncorrectOperationException e) {
            CommonRefactoringUtil.showErrorMessage(
                RefactoringLocalize.errorTitle(),
                LocalizeValue.ofNullable(e.getMessage()),
                "refactoring.moveFile",
                project
            );
            return false;
        }
        collected.add(psiElement);
        return true;
    }

    /**
     * Return couple of elements.
     * <p>
     * If first element is type - second will be same element
     * <p>
     * if first element is namespace declaration - second will namespace as element (global namespace object not c# file declaration)
     */
    public static Set<Couple<DotNetNamedElement>> findTypesAndNamespaces(PsiElement element) {
        Set<Couple<DotNetNamedElement>> result = new LinkedHashSet<>();
        element.accept(new CSharpRecursiveElementVisitor() {
            @Override
            public void visitTypeDeclaration(CSharpTypeDeclaration declaration) {
                super.visitTypeDeclaration(declaration);

                result.add(Couple.of(declaration, declaration));
            }

            @Override
            @RequiredReadAction
            public void visitNamespaceDeclaration(CSharpNamespaceDeclaration declaration) {
                super.visitNamespaceDeclaration(declaration);

                DotNetPsiSearcher searcher = DotNetPsiSearcher.getInstance(declaration.getProject());
                DotNetNamespaceAsElement namespace =
                    searcher.findNamespace(declaration.getPresentableQName(), GlobalSearchScope.projectScope(declaration.getProject()));

                result.add(Couple.<DotNetNamedElement>of(declaration, namespace));
            }
        });
        return result;
    }
}
