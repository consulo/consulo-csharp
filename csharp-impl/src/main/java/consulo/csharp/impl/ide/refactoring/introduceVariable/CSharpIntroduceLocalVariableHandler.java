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

package consulo.csharp.impl.ide.refactoring.introduceVariable;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.access.RequiredWriteAction;
import consulo.application.Result;
import consulo.csharp.impl.ide.completion.expected.ExpectedTypeInfo;
import consulo.csharp.impl.ide.completion.expected.ExpectedTypeVisitor;
import consulo.csharp.impl.ide.highlight.check.impl.CS0023;
import consulo.csharp.impl.localize.CSharpRefactoringLocalize;
import consulo.csharp.lang.impl.ide.codeStyle.CSharpCodeGenerationStyle;
import consulo.csharp.lang.impl.psi.CSharpFileFactory;
import consulo.csharp.lang.impl.psi.CSharpTypeRefPresentationUtil;
import consulo.csharp.lang.impl.psi.source.CSharpExpressionStatementImpl;
import consulo.csharp.lang.impl.psi.source.CSharpMethodCallExpressionImpl;
import consulo.csharp.lang.impl.psi.source.resolve.type.CSharpLambdaResolveResult;
import consulo.csharp.impl.lang.psi.CSharpConstantUtil;
import consulo.csharp.lang.psi.CSharpLocalVariable;
import consulo.csharp.lang.psi.CSharpReferenceExpression;
import consulo.csharp.module.extension.CSharpLanguageVersion;
import consulo.csharp.module.extension.CSharpModuleUtil;
import consulo.dotnet.DotNetTypes;
import consulo.dotnet.psi.DotNetExpression;
import consulo.dotnet.psi.DotNetType;
import consulo.dotnet.psi.DotNetVariable;
import consulo.dotnet.psi.resolve.DotNetTypeRef;
import consulo.dotnet.psi.resolve.DotNetTypeResolveResult;
import consulo.language.editor.WriteCommandAction;
import consulo.language.editor.refactoring.RefactoringBundle;
import consulo.document.util.TextRange;
import consulo.language.editor.refactoring.introduce.inplace.InplaceVariableIntroducer;
import consulo.language.editor.refactoring.rename.inplace.SelectableInlayPresentation;
import consulo.language.editor.refactoring.rename.inplace.TemplateInlayUtil;
import consulo.language.editor.template.TemplateManager;
import consulo.language.editor.template.TemplateState;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiWhiteSpace;
import consulo.project.Project;
import consulo.ui.CheckBox;
import consulo.ui.Component;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.VerticalLayout;
import consulo.util.lang.StringUtil;

import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.List;

/**
 * @author VISTALL
 * @since 26.03.14
 */
public class CSharpIntroduceLocalVariableHandler extends CSharpIntroduceHandler
{
	public CSharpIntroduceLocalVariableHandler()
	{
		super(RefactoringBundle.message("introduce.variable.title"));
	}

	@RequiredReadAction
	@Override
	protected Collection<String> getSuggestedNames(DotNetExpression initializer)
	{
		Collection<String> suggestedNames = super.getSuggestedNames(initializer);
		if(initializer instanceof CSharpMethodCallExpressionImpl)
		{
			DotNetExpression callExpression = ((CSharpMethodCallExpressionImpl) initializer).getCallExpression();
			if(callExpression instanceof CSharpReferenceExpression && ((CSharpReferenceExpression) callExpression).getQualifier() == null)
			{
				removeCollisionOnNonQualifiedReferenceExpressions(suggestedNames, (CSharpReferenceExpression) callExpression);
			}
		}
		else if(initializer instanceof CSharpReferenceExpression && ((CSharpReferenceExpression) initializer).getQualifier() == null)
		{
			removeCollisionOnNonQualifiedReferenceExpressions(suggestedNames, (CSharpReferenceExpression) initializer);
		}
		return suggestedNames;
	}

	@RequiredReadAction
	@Override
	protected String getDeclarationString(CSharpIntroduceOperation operation, String initExpression)
	{
		StringBuilder builder = new StringBuilder();
		DotNetExpression initializer = operation.getInitializer();
		boolean useVar = CSharpCodeGenerationStyle.of(operation.getProject()).get(CSharpCodeGenerationStyle.USE_VAR_FOR_EXTRACT_LOCAL_VARIABLE);
		buildVariableTypeString(operation.getProject(), initializer, builder, useVar);
		builder.append(" ").append(operation.getName()).append(" = ").append(initExpression);
		PsiElement parent = initializer.getParent();
		if(!(parent instanceof CSharpExpressionStatementImpl) || !StringUtil.endsWith(parent.getText(), ";") || ((CSharpExpressionStatementImpl) parent).getExpression() != initializer)
		{
			builder.append(";");
		}
		builder.append('\n');
		return builder.toString();
	}

	@Override
	protected InplaceVariableIntroducer<PsiElement> createVariableIntroducer(CSharpLocalVariable target, CSharpIntroduceOperation operation, List<PsiElement> occurrences)
	{
		return new CSharpInplaceVariableIntroducer(target, operation, occurrences)
		{
			private @Nullable CheckBox myUseVarType;
			private @Nullable CheckBox myConstant;

			private boolean mySetVarAfterConstant;

			{
				// the lookup of the name tells how to reach the options behind the gear
				if(hasOptions())
				{
					initPopupOptionsAdvertisement();
				}
			}

			@RequiredReadAction
			@Override
			protected int getVariableEndOffset(DotNetVariable variable)
			{
				if(variable instanceof CSharpLocalVariable)
				{
					PsiElement parent = variable.getParent();
					return parent.getTextRange().getEndOffset();
				}
				return super.getVariableEndOffset(variable);
			}

			@RequiredReadAction
			private boolean hasOptions()
			{
				DotNetExpression initializer = getVariable() instanceof CSharpLocalVariable variable ? variable.getInitializer() : null;
				return initializer != null && (canUseVar(initializer) || CSharpConstantUtil.isConstant(initializer));
			}

			/**
			 * The options are behind a gear after the name rather than in a balloon: whether the type of the variable is
			 * var, and whether it is a constant.
			 */
			@Override
			@RequiredUIAccess
			protected void afterTemplateStart()
			{
				super.afterTemplateStart();
				TemplateState templateState = TemplateManager.getInstance(myProject).getTemplateState(myEditor);
				if(templateState == null)
				{
					return;
				}

				TextRange currentVariableRange = templateState.getCurrentVariableRange();
				if(currentVariableRange == null)
				{
					return;
				}

				if(!hasOptions())
				{
					return;
				}

				SelectableInlayPresentation presentation = TemplateInlayUtil.createSettingsPresentation(templateState.getEditor());
				TemplateInlayUtil.SelectableTemplateElement templateElement = new TemplateInlayUtil.SelectableTemplateElement(presentation);
				TemplateInlayUtil.createNavigatableButtonWithPopup(templateState,
						currentVariableRange.getEndOffset(),
						presentation,
						createOptions(),
						templateElement,
						false);
			}

			@RequiredUIAccess
			private Component createOptions()
			{
				VerticalLayout options = VerticalLayout.create();
				CSharpLocalVariable variable = (CSharpLocalVariable) getVariable();
				DotNetExpression initializer = variable == null ? null : variable.getInitializer();
				myUseVarType = null;
				myConstant = null;
				if(initializer == null)
				{
					return options;
				}

				if(canUseVar(initializer))
				{
					CheckBox useVarType = CheckBox.create(CSharpRefactoringLocalize.introduceVariableDeclareVarType());
					useVarType.setValue(variable.toTypeRef(false) == DotNetTypeRef.AUTO_TYPE || isVarType(variable));
					useVarType.addValueListener(e ->
					{
						CSharpCodeGenerationStyle.of(myProject).set(CSharpCodeGenerationStyle.USE_VAR_FOR_EXTRACT_LOCAL_VARIABLE, useVarType.getValueOrError());
						doVarType(initializer, useVarType.getValueOrError());
					});
					myUseVarType = useVarType;
					options.add(useVarType);
				}

				if(CSharpConstantUtil.isConstant(initializer))
				{
					CheckBox constant = CheckBox.create(CSharpRefactoringLocalize.introduceVariableDeclareConst());
					constant.setValue(variable.isConstant());
					constant.addValueListener(e -> doConstantOrRemove(constant.getValueOrError()));
					myConstant = constant;
					options.add(constant);
				}
				return options;
			}

			@RequiredReadAction
			private boolean isVarType(CSharpLocalVariable variable)
			{
				DotNetType type = variable.getType();
				return type != null && "var".equals(type.getText());
			}

			@RequiredUIAccess
			private void doConstantOrRemove(final boolean value)
			{
				PsiDocumentManager.getInstance(myProject).commitAllDocuments();

				if(value)
				{
					final CSharpLocalVariable temp = (CSharpLocalVariable) getVariable();
					assert temp != null;

					if(temp.toTypeRef(false) == DotNetTypeRef.AUTO_TYPE)
					{
						boolean oldValue = CSharpCodeGenerationStyle.of(myProject).get(CSharpCodeGenerationStyle.USE_VAR_FOR_EXTRACT_LOCAL_VARIABLE);

						mySetVarAfterConstant = myUseVarType != null && myUseVarType.getValueOrError();

						if(myUseVarType != null)
						{
							myUseVarType.setValue(false);
						}

						CSharpCodeGenerationStyle.of(myProject).set(CSharpCodeGenerationStyle.USE_VAR_FOR_EXTRACT_LOCAL_VARIABLE, oldValue);
					}
				}
				else if(mySetVarAfterConstant && myUseVarType != null)
				{
					myUseVarType.setValue(true);
					mySetVarAfterConstant = false;
				}

				new WriteCommandAction(myProject, getCommandName(), getCommandName())
				{
					@Override
					@RequiredWriteAction
					protected void run(Result result) throws Throwable
					{
						final CSharpLocalVariable temp = (CSharpLocalVariable) getVariable();
						assert temp != null;
						if(value)
						{
							if(temp.isConstant())
							{
								return;
							}
							DotNetType type = temp.getType();
							CSharpLocalVariable localVariable = CSharpFileFactory.createLocalVariable(myProject, "const int b;");
							PsiElement first = localVariable.getConstantKeywordElement();
							PsiElement last = first.getNode().getTreeNext().getPsi();
							temp.addRangeBefore(first, last, type);
						}
						else
						{
							PsiElement constantKeywordElement = temp.getConstantKeywordElement();

							if(constantKeywordElement != null)
							{
								PsiElement nextSibling = constantKeywordElement.getNextSibling();

								constantKeywordElement.delete();
								if(nextSibling instanceof PsiWhiteSpace)
								{
									temp.getNode().removeChild(nextSibling.getNode());
								}
							}
						}
					}
				}.execute();
			}

			@RequiredUIAccess
			private void doVarType(final DotNetExpression initializer, final boolean value)
			{
				PsiDocumentManager.getInstance(myProject).commitAllDocuments();

				final CSharpLocalVariable temp = (CSharpLocalVariable) getVariable();
				if(temp != null && temp.isConstant() && myConstant != null)
				{
					myConstant.setValue(false);
				}

				new WriteCommandAction(myProject, getCommandName(), getCommandName())
				{
					@Override
					@RequiredWriteAction
					protected void run(Result result) throws Throwable
					{
						final CSharpLocalVariable temp = (CSharpLocalVariable) getVariable();
						assert temp != null;

						StringBuilder builder = new StringBuilder();

						buildVariableTypeString(myProject, initializer, builder, value);

						DotNetType varType = CSharpFileFactory.createType(myProject, builder);

						temp.getType().replace(varType);
					}
				}.execute();
			}
		};
	}

	@RequiredReadAction
	private static void buildVariableTypeString(Project project, DotNetExpression initializer, StringBuilder builder, boolean value)
	{
		if(value && canUseVar(initializer))
		{
			builder.append("var");
		}
		else
		{
			DotNetTypeRef initializerTypeRef = initializer.toTypeRef(true);
			if(initializerTypeRef == DotNetTypeRef.AUTO_TYPE || initializerTypeRef == DotNetTypeRef.ERROR_TYPE || initializerTypeRef == DotNetTypeRef.UNKNOWN_TYPE)
			{
				builder.append(StringUtil.getShortName(DotNetTypes.System.Object));
			}
			else
			{
				DotNetTypeResolveResult typeResolveResult = initializerTypeRef.resolve();
				if(typeResolveResult instanceof CSharpLambdaResolveResult)
				{
					List<ExpectedTypeInfo> expectedTypeRefs = ExpectedTypeVisitor.findExpectedTypeRefs(initializer);
					if(!expectedTypeRefs.isEmpty())
					{
						CSharpTypeRefPresentationUtil.appendTypeRef(builder, expectedTypeRefs.get(0).getTypeRef(), CSharpTypeRefPresentationUtil.TYPE_KEYWORD);
						return;
					}
				}

				CSharpTypeRefPresentationUtil.appendTypeRef(builder, initializerTypeRef, CSharpTypeRefPresentationUtil.TYPE_KEYWORD);
			}
		}
	}

	@RequiredReadAction
	public static boolean canUseVar(DotNetExpression initializer)
	{
		if(!CSharpModuleUtil.findLanguageVersion(initializer).isAtLeast(CSharpLanguageVersion._3_0))
		{
			return false;
		}
		if(CS0023.isNullConstant(initializer))
		{
			return false;
		}
		DotNetTypeRef initializerType = initializer.toTypeRef(false);
		DotNetTypeResolveResult typeResolveResult = initializerType.resolve();
		if(typeResolveResult instanceof CSharpLambdaResolveResult && ((CSharpLambdaResolveResult) typeResolveResult).getTarget() == null)
		{
			return false;
		}
		return true;
	}

	private void removeCollisionOnNonQualifiedReferenceExpressions(Collection<String> suggestedNames, CSharpReferenceExpression referenceExpression)
	{
		String referenceName = referenceExpression.getReferenceName();
		suggestedNames.remove(referenceName);

		int index = 1;
		String lastName = null;
		while(suggestedNames.contains(lastName = (referenceName + index)))
		{
			index++;
		}
		suggestedNames.add(lastName);
	}
}
