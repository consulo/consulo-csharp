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

package consulo.csharp.impl.ide.refactoring.copy;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.access.RequiredWriteAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.csharp.impl.ide.refactoring.util.CSharpNameSuggesterUtil;
import consulo.csharp.lang.impl.psi.CSharpFileFactory;
import consulo.csharp.lang.impl.psi.CSharpRecursiveElementVisitor;
import consulo.csharp.lang.psi.CSharpConstructorDeclaration;
import consulo.csharp.lang.psi.CSharpReferenceExpression;
import consulo.csharp.lang.psi.CSharpTypeDeclaration;
import consulo.dotnet.psi.DotNetNamedElement;
import consulo.language.editor.refactoring.copy.CopyFilesOrDirectoriesDialog;
import consulo.language.editor.refactoring.copy.CopyFilesOrDirectoriesHandler;
import consulo.language.editor.refactoring.copy.CopyHandler;
import consulo.language.editor.refactoring.copy.CopyHandlerDelegateBase;
import consulo.language.editor.refactoring.localize.RefactoringLocalize;
import consulo.language.editor.refactoring.util.CommonRefactoringUtil;
import consulo.language.editor.refactoring.util.PlatformPackageUtil;
import consulo.language.editor.util.EditorHelper;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.IncorrectOperationException;
import consulo.localize.LocalizeValue;
import consulo.logging.Logger;
import consulo.project.Project;
import consulo.project.ui.wm.ToolWindowManager;
import consulo.ui.MessageBoxes;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.undoRedo.CommandProcessor;
import consulo.util.io.FileUtil;
import consulo.util.lang.StringUtil;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.concurrent.CompletionException;

/**
 * Copies a type as the copy of its file, and gives the copied type the name of the new file.
 *
 * @author VISTALL
 * @since 24.10.2015
 */
@ExtensionImpl
public class CSharpCopyClassHandlerDelegate extends CopyHandlerDelegateBase {
    private static final Logger LOG = Logger.getInstance(CSharpCopyClassHandlerDelegate.class);

    @Override
    public boolean canCopy(PsiElement[] elements, boolean fromUpdate) {
        return elements.length == 1 && elements[0] instanceof CSharpTypeDeclaration;
    }

    @Override
    @RequiredUIAccess
    public void doCopy(PsiElement[] elements, PsiDirectory defaultTargetDirectory) {
        CSharpTypeDeclaration typeDeclaration = (CSharpTypeDeclaration) elements[0];

        PsiDirectory targetDirectory = defaultTargetDirectory != null
            ? defaultTargetDirectory
            : PlatformPackageUtil.getDirectory(typeDeclaration.getContainingFile());
        if (targetDirectory == null) {
            showCopyDialog(typeDeclaration, null, typeDeclaration.getProject());
            return;
        }

        Project project = targetDirectory.getProject();
        CopyFilesOrDirectoriesHandler.resolveDirectoryAsync(targetDirectory).whenComplete((resolved, error) -> {
            if (error != null) {
                LOG.error(error);
                return;
            }
            if (resolved != null) {
                showCopyDialog(typeDeclaration, resolved, project);
            }
        });
    }

    @RequiredUIAccess
    private static void showCopyDialog(CSharpTypeDeclaration typeDeclaration, @Nullable PsiDirectory targetDirectory, Project project) {
        PsiElement[] files = {typeDeclaration.getContainingFile()};
        CopyFilesOrDirectoriesDialog dialog = new CopyFilesOrDirectoriesDialog(files, targetDirectory, project, false);
        dialog.showAsync()
            .thenAccept(copy -> {
                PsiDirectory directory = dialog.getTargetDirectory();
                String newName = dialog.getNewName();
                if (Boolean.TRUE.equals(copy) && directory != null && newName != null) {
                    copyType(typeDeclaration, newName, directory, false, dialog.openInEditor());
                }
            })
            .exceptionally(CSharpCopyClassHandlerDelegate::logError);
    }

    @Override
    @RequiredUIAccess
    public void doClone(PsiElement element) {
        CSharpTypeDeclaration typeDeclaration = (CSharpTypeDeclaration) element;
        PsiDirectory targetDirectory = PlatformPackageUtil.getDirectory(element);
        if (targetDirectory == null) {
            return;
        }

        PsiElement[] files = {typeDeclaration.getContainingFile()};
        CopyFilesOrDirectoriesDialog dialog = new CopyFilesOrDirectoriesDialog(files, null, element.getProject(), true);
        dialog.showAsync()
            .thenAccept(copy -> {
                String newName = dialog.getNewName();
                if (Boolean.TRUE.equals(copy) && newName != null) {
                    copyType(typeDeclaration, newName, targetDirectory, true, true);
                }
            })
            .exceptionally(CSharpCopyClassHandlerDelegate::logError);
    }

    /**
     * The end of a dialog chain: what the copy threw before it had a future of its own.
     */
    private static @Nullable Void logError(Throwable error) {
        LOG.error(error instanceof CompletionException && error.getCause() != null ? error.getCause() : error);
        return null;
    }

    @RequiredUIAccess
    private static void copyType(
        CSharpTypeDeclaration typeDeclaration,
        String newName,
        PsiDirectory targetDirectory,
        boolean doClone,
        boolean openInEditor
    ) {
        Project project = targetDirectory.getProject();
        PsiFile file = typeDeclaration.getContainingFile();
        CopiedTypeRename rename = CopiedTypeRename.create(typeDeclaration, newName);
        LocalizeValue title = doClone
            ? RefactoringLocalize.copyHandlerCloneFilesDirectories()
            : RefactoringLocalize.copyHandlerCopyFilesDirectories();

        // the overwrite of a file in the way and the copy are commands of one group, so the copy stays one undo step
        Object commandGroup = new Object();
        CommonRefactoringUtil.checkFileExistAsync(targetDirectory, null, file, newName, RefactoringLocalize.commandNameCopy(), commandGroup)
            .thenApply(skip -> skip ? null : copyFile(file, newName, targetDirectory, rename, title, commandGroup))
            .whenComplete((copy, error) -> {
                if (error != null) {
                    Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
                    if (cause instanceof IncorrectOperationException || cause instanceof IOException) {
                        MessageBoxes.okError(LocalizeValue.ofNullable(cause.getMessage()))
                            .title(RefactoringLocalize.errorTitle())
                            .showAsync(project);
                    }
                    else {
                        LOG.error(cause);
                    }
                    return;
                }

                if (copy == null) {
                    return;
                }
                CopyHandler.updateSelectionInActiveProjectView(copy, project, doClone);
                if (openInEditor) {
                    EditorHelper.openInEditorAsync(copy).whenCompleteAsync((editor, openError) -> {
                        if (openError == null && editor != null && !editor.isDisposed() && !project.isDisposed()) {
                            ToolWindowManager.getInstance(project).activateEditorComponent();
                        }
                    }, project.getUIAccess());
                }
            });
    }

    /**
     * Copies the file and renames the type in the copy, as one command.
     *
     * @return the copy, {@code null} when a file of that name is still in the way
     */
    @RequiredUIAccess
    private static @Nullable PsiFile copyFile(
        PsiFile file,
        String newName,
        PsiDirectory targetDirectory,
        @Nullable CopiedTypeRename rename,
        LocalizeValue title,
        Object commandGroup
    ) {
        return CommandProcessor.getInstance().<@Nullable PsiFile>newCommand()
            .project(targetDirectory.getProject())
            .name(title)
            .groupId(commandGroup)
            .inWriteAction()
            .compute(() -> {
                // the question about a file in the way is answered by now: one still there is skipped, so the copy is done on return
                PsiFile copy = CopyFilesOrDirectoriesHandler
                    .copyToDirectoryAsync(file, newName, targetDirectory, new int[]{1}, title.get())
                    .getNow(null);
                if (copy != null && rename != null) {
                    rename.apply(copy);
                }
                return copy;
            });
    }

    /**
     * Gives a copied type the name of its new file: the type, its constructors and the places where the type names itself.
     * They are found in the original, before the copy is made, and addressed in the copy by their position in the file.
     */
    private static class CopiedTypeRename {
        private final String myOldName;
        private final String myNewName;
        private final int myTypeIndex;
        private final int myReferenceCount;
        private final BitSet mySelfReferences;

        private CopiedTypeRename(String oldName, String newName, int typeIndex, int referenceCount, BitSet selfReferences) {
            myOldName = oldName;
            myNewName = newName;
            myTypeIndex = typeIndex;
            myReferenceCount = referenceCount;
            mySelfReferences = selfReferences;
        }

        /**
         * @return {@code null} when the type keeps its name: the new file is named after it, or its name is not an identifier
         */
        @RequiredReadAction
        static @Nullable CopiedTypeRename create(CSharpTypeDeclaration typeDeclaration, String newFileName) {
            String oldName = typeDeclaration.getName();
            String newName = FileUtil.getNameWithoutExtension(newFileName);
            if (oldName == null || StringUtil.equals(oldName, newName) || !CSharpNameSuggesterUtil.isIdentifier(newName)) {
                return null;
            }

            // the declaration as it stands in the file - the copied element may be another view of it
            PsiFile file = typeDeclaration.getContainingFile();
            CSharpTypeDeclaration declared =
                PsiTreeUtil.findElementOfClassAtOffset(file, typeDeclaration.getTextOffset(), CSharpTypeDeclaration.class, false);
            if (declared == null) {
                return null;
            }

            int typeIndex = findTypes(file).indexOf(declared);
            List<CSharpReferenceExpression> references = findReferences(declared);
            BitSet selfReferences = new BitSet(references.size());
            for (int i = 0; i < references.size(); i++) {
                if (isSelfReference(typeDeclaration, references.get(i))) {
                    selfReferences.set(i);
                }
            }
            return new CopiedTypeRename(oldName, newName, typeIndex, references.size(), selfReferences);
        }

        @RequiredWriteAction
        void apply(PsiFile copyFile) {
            List<CSharpTypeDeclaration> types = findTypes(copyFile);
            CSharpTypeDeclaration copy = myTypeIndex >= 0 && myTypeIndex < types.size() ? types.get(myTypeIndex) : null;
            List<CSharpReferenceExpression> references = copy != null ? findReferences(copy) : List.of();
            if (copy == null || !myOldName.equals(copy.getName()) || references.size() != myReferenceCount) {
                LOG.warn("The copy " + copyFile.getName() + " differs from its original, the type " + myOldName + " is not renamed");
                return;
            }

            Project project = copy.getProject();
            PsiElement typeIdentifier = copy.getNameIdentifier();
            if (typeIdentifier != null) {
                typeIdentifier.replace(CSharpFileFactory.createIdentifier(project, myNewName));
            }

            for (DotNetNamedElement member : copy.getMembers()) {
                if (member instanceof CSharpConstructorDeclaration constructor) {
                    PsiElement constructorIdentifier = constructor.getNameIdentifier();
                    if (constructorIdentifier != null) {
                        constructorIdentifier.replace(CSharpFileFactory.createIdentifier(project, myNewName));
                    }
                }
            }

            for (int i = mySelfReferences.nextSetBit(0); i >= 0; i = mySelfReferences.nextSetBit(i + 1)) {
                references.get(i).handleElementRename(myNewName);
            }
        }

        private static List<CSharpTypeDeclaration> findTypes(PsiFile file) {
            return new ArrayList<>(PsiTreeUtil.findChildrenOfType(file, CSharpTypeDeclaration.class));
        }

        private static List<CSharpReferenceExpression> findReferences(CSharpTypeDeclaration typeDeclaration) {
            List<CSharpReferenceExpression> references = new ArrayList<>();
            typeDeclaration.accept(new CSharpRecursiveElementVisitor() {
                @Override
                public void visitReferenceExpression(CSharpReferenceExpression expression) {
                    super.visitReferenceExpression(expression);

                    references.add(expression);
                }
            });
            return references;
        }

        @RequiredReadAction
        private static boolean isSelfReference(CSharpTypeDeclaration typeDeclaration, CSharpReferenceExpression expression) {
            if (expression.kind() == CSharpReferenceExpression.ResolveToKind.THIS
                || expression.kind() == CSharpReferenceExpression.ResolveToKind.BASE) {
                return false;
            }

            PsiElement resolveTarget = expression.resolve();
            return typeDeclaration.isEquivalentTo(resolveTarget)
                || resolveTarget instanceof CSharpConstructorDeclaration && typeDeclaration.isEquivalentTo(resolveTarget.getParent());
        }
    }
}
