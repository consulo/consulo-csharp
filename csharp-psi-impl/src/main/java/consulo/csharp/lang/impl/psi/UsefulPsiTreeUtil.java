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
package consulo.csharp.lang.impl.psi;

import consulo.annotation.access.RequiredReadAction;
import consulo.csharp.lang.psi.CSharpTokens;
import consulo.language.ast.ASTNode;
import consulo.language.ast.StandardTokenTypes;
import consulo.language.psi.PsiComment;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiWhiteSpace;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.util.collection.ArrayUtil;
import consulo.util.collection.SmartList;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * @author Fedor.Korotkov
 */
public class UsefulPsiTreeUtil {
    public static ASTNode[] findChildrenRange(ASTNode[] elements, int startOffset, int endOffset) {
        int i = findChildIndex(elements, startOffset);
        int j = findChildIndex(elements, endOffset);
        i = i == -1 ? 0 : i;
        j = j == -1 ? elements.length : j;
        // trim
        while (0 < j && j < elements.length && elements[j].getElementType() == StandardTokenTypes.WHITE_SPACE) {
            --j;
        }
        int to = j;
        if (j < elements.length && elements[j].getElementType() != CSharpTokens.SEMICOLON) {
            // try eat until ';'
            while (j + 1 < elements.length
                && (elements[j + 1].getElementType() == CSharpTokens.SEMICOLON ||
                elements[j + 1].getElementType() == StandardTokenTypes.WHITE_SPACE)) {
                ++j;
                if (elements[j].getElementType() == CSharpTokens.SEMICOLON) {
                    to = j;
                }
            }
        }
        to = Math.min(elements.length, to + 1);
        if (to < i) {
            return ASTNode.EMPTY_ARRAY;
        }
        return Arrays.copyOfRange(elements, i, to);
    }

    private static int findChildIndex(ASTNode[] children, int offset) {
        for (int i = 0, length = children.length; i < length; i++) {
            ASTNode child = children[i];
            if (child.getTextRange().contains(offset)) {
                return i;
            }
        }

        return -1;
    }

    public static boolean isWhitespaceOrComment(PsiElement element) {
        return element instanceof PsiWhiteSpace || element instanceof PsiComment;
    }

    public static @Nullable List<PsiElement> getPathToParentOfType(@Nullable PsiElement element, Class<? extends PsiElement> aClass) {
        if (element == null) {
            return null;
        }
        List<PsiElement> result = new ArrayList<>();
        while (element != null) {
            result.add(element);
            if (aClass.isInstance(element)) {
                return result;
            }
            if (element instanceof PsiFile) {
                return null;
            }
            element = element.getParent();
        }

        return null;
    }

    @RequiredReadAction
    public static @Nullable PsiElement getNextSiblingSkippingWhiteSpacesAndComments(PsiElement sibling) {
        return getSiblingSkippingCondition(sibling, PsiElement::getNextSibling, UsefulPsiTreeUtil::isWhitespaceOrComment, true);
    }

    @RequiredReadAction
    public static @Nullable PsiElement getPrevSiblingSkipWhiteSpacesAndComments(@Nullable PsiElement sibling, boolean strictly) {
        return getPrevSiblingSkippingCondition(sibling, UsefulPsiTreeUtil::isWhitespaceOrComment, strictly);
    }

    public static @Nullable ASTNode getPrevSiblingSkipWhiteSpacesAndComments(@Nullable ASTNode sibling) {
        if (sibling == null) {
            return null;
        }
        ASTNode result = sibling.getTreePrev();
        while (result != null && isWhitespaceOrComment(result.getPsi())) {
            result = result.getTreePrev();
        }
        return result;
    }

    @RequiredReadAction
    public static @Nullable PsiElement getPrevSiblingSkipWhiteSpaces(@Nullable PsiElement sibling, boolean strictly) {
        return getPrevSiblingSkippingCondition(sibling, element -> element instanceof PsiWhiteSpace, strictly);
    }

    @RequiredReadAction
    public static @Nullable PsiElement getPrevSiblingSkippingCondition(
        @Nullable PsiElement sibling,
        Predicate<PsiElement> condition,
        boolean strictly
    ) {
        return getSiblingSkippingCondition(sibling, PsiElement::getPrevSibling, condition, strictly);
    }

    @RequiredReadAction
    public static @Nullable PsiElement getSiblingSkippingCondition(
        @Nullable PsiElement sibling,
        @RequiredReadAction Function<PsiElement, PsiElement> nextSibling,
        @RequiredReadAction Predicate<PsiElement> condition,
        boolean strictly
    ) {
        if (sibling == null) {
            return null;
        }
        if (sibling instanceof PsiFile) {
            return sibling;
        }
        PsiElement result = strictly ? nextSibling.apply(sibling) : sibling;
        while (result != null && !(result instanceof PsiFile) && condition.test(result)) {
            result = nextSibling.apply(result);
        }
        return result;
    }

    @RequiredReadAction
    public static <T extends PsiElement> T @Nullable [] getChildrenOfType(
        @Nullable PsiElement element,
        Class<T> aClass,
        @Nullable PsiElement lastParent
    ) {
        if (element == null) {
            return null;
        }

        List<T> result = null;
        for (PsiElement child = element.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (lastParent == child) {
                break;
            }
            if (aClass.isInstance(child)) {
                if (result == null) {
                    result = new SmartList<>();
                }
                //noinspection unchecked
                result.add((T) child);
            }
        }
        return result == null ? null : ArrayUtil.toObjectArray(result, aClass);
    }

    public static boolean isAncestor(PsiElement element, List<PsiElement> children, boolean strict) {
        for (PsiElement child : children) {
            if (child != null && !PsiTreeUtil.isAncestor(element, child, strict)) {
                return false;
            }
        }
        return true;
    }
}
