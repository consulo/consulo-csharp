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
package consulo.csharp.lang.impl.psi.source;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.access.RequiredWriteAction;
import consulo.application.util.function.CommonProcessors;
import consulo.csharp.lang.impl.psi.CSharpMacroElementVisitor;
import consulo.csharp.lang.impl.psi.CSharpPreprocessorTokens;
import consulo.csharp.lang.impl.psi.light.CSharpPreprocessorLightVariable;
import consulo.csharp.lang.psi.CSharpPreprocessorDefine;
import consulo.csharp.lang.psi.CSharpPreprocessorVariable;
import consulo.document.util.TextRange;
import consulo.dotnet.module.extension.DotNetSimpleModuleExtension;
import consulo.language.ast.IElementType;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiRecursiveElementWalkingVisitor;
import consulo.language.psi.PsiReference;
import consulo.language.psi.resolve.ResolveCache;
import consulo.language.util.IncorrectOperationException;
import consulo.language.util.ModuleUtilCore;
import consulo.util.lang.Comparing;
import consulo.util.lang.ref.SimpleReference;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * @author VISTALL
 * @since 2014-01-24
 */
public class CSharpPreprocessorReferenceExpressionImpl extends CSharpPreprocessorElementImpl implements CSharpPreprocessorExpression, PsiReference {
    public CSharpPreprocessorReferenceExpressionImpl(IElementType type) {
        super(type);
    }

    @Override
    public PsiReference getReference() {
        return this;
    }

    @Override
    public void accept(CSharpMacroElementVisitor visitor) {
        visitor.visitReferenceExpression(this);
    }

    @Override
    @RequiredReadAction
    public PsiElement getElement() {
        return findNotNullChildByType(CSharpPreprocessorTokens.IDENTIFIER);
    }

    @Override
    @RequiredReadAction
    public TextRange getRangeInElement() {
        PsiElement element = getElement();
        return new TextRange(0, element.getTextLength());
    }

    @Override
    @RequiredReadAction
    public @Nullable PsiElement resolve() {
        return ResolveCache.getInstance(getProject()).resolveWithCaching(
            this,
            (expression, incompleteCode) -> {
                SimpleReference<CSharpPreprocessorVariable> ref = SimpleReference.create();
                collect(it -> {
                    if (Comparing.equal(it.getName(), getElement().getText())) {
                        ref.set(it);
                        return false;
                    }
                    return true;
                });
                return ref.get();
            },
            true,
            true
        );
    }

    @Override
    @RequiredReadAction
    public String getCanonicalText() {
        return getText();
    }

    @Override
    @RequiredWriteAction
    public PsiElement handleElementRename(String s) throws IncorrectOperationException {
        return null;
    }

    @Override
    @RequiredWriteAction
    public PsiElement bindToElement(PsiElement element) throws IncorrectOperationException {
        return null;
    }

    @Override
    @RequiredReadAction
    public boolean isReferenceTo(PsiElement element) {
        return resolve() == element;
    }

    @Override
    @RequiredReadAction
    public Object[] getVariants() {
        CommonProcessors.CollectUniquesProcessor<CSharpPreprocessorVariable> processor = new CommonProcessors.CollectUniquesProcessor<>();
        collect(processor);
        return processor.toArray(CSharpPreprocessorVariable.ARRAY_FACTORY);
    }

    @RequiredReadAction
    protected void collect(Predicate<CSharpPreprocessorVariable> processor) {
        DotNetSimpleModuleExtension<?> extension = ModuleUtilCore.getExtension(this, DotNetSimpleModuleExtension.class);
        if (extension == null) {
            return;
        }

        Map<String, CSharpPreprocessorVariable> map = new HashMap<>();
        for (String name : extension.getVariables()) {
            CSharpPreprocessorLightVariable variable = new CSharpPreprocessorLightVariable(extension.getModule(), getElement(), name);
            map.put(name, variable);
        }

        getContainingFile().accept(new PsiRecursiveElementWalkingVisitor() {
            @Override
            @RequiredReadAction
            public void visitElement(PsiElement element) {
                super.visitElement(element);

                if (element instanceof CSharpPreprocessorDefine preprocessorDef) {
                    String varName = preprocessorDef.getVarName();

                    if (varName == null) {
                        return;
                    }

                    if (preprocessorDef.isUnDef()) {
                        map.remove(varName);
                    }
                    else {
                        map.put(varName, preprocessorDef.getVariable());
                    }
                }

                if (CSharpPreprocessorReferenceExpressionImpl.this.isEquivalentTo(element)) {
                    stopWalking();
                }
            }
        });

        for (CSharpPreprocessorVariable variable : map.values()) {
            if (!processor.test(variable)) {
                break;
            }
        }
    }

    @Override
    @RequiredReadAction
    public boolean isSoft() {
        return true;
    }
}
