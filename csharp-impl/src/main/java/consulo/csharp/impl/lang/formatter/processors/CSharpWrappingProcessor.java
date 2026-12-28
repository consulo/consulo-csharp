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

package consulo.csharp.impl.lang.formatter.processors;

import consulo.csharp.impl.ide.codeStyle.CSharpCodeStyle;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.csharp.lang.impl.psi.CSharpElements;
import consulo.csharp.lang.impl.psi.source.*;
import consulo.csharp.lang.psi.*;
import consulo.dotnet.psi.DotNetStatement;
import consulo.language.ast.ASTNode;
import consulo.language.ast.IElementType;
import consulo.language.codeStyle.CommonCodeStyleSettings;
import consulo.language.codeStyle.Wrap;
import consulo.language.codeStyle.WrapType;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiUtilCore;

import org.jspecify.annotations.Nullable;

/**
 * @author VISTALL
 * @since 11.11.14
 */
public class CSharpWrappingProcessor
{
	private final ASTNode myNode;
	private final CommonCodeStyleSettings myCodeStyleSettings;
	private final CodeStyleValues myCustomSettings;

	public CSharpWrappingProcessor(ASTNode node, CommonCodeStyleSettings codeStyleSettings, CodeStyleValues customSettings)
	{
		myNode = node;
		myCodeStyleSettings = codeStyleSettings;
		myCustomSettings = customSettings;
	}

	/**
	 * @return the wrap all values of an array initializer share, else they could not be chopped down together
	 */
	public Wrap createArrayValueWrap()
	{
		return Wrap.createWrap(WrapType.byLegacyRepresentation(myCodeStyleSettings.ARRAY_INITIALIZER_WRAP), true);
	}

	/**
	 * @param arrayValueWrap the one of the parent
	 */
	@Nullable
	public Wrap getWrap(@Nullable Wrap arrayValueWrap)
	{
		IElementType elementType = myNode.getElementType();
		if(elementType == CSharpTokens.NON_ACTIVE_SYMBOL)
		{
			return null;
		}

		PsiElement psi = myNode.getPsi();
		PsiElement parentPsi = psi.getParent();

		if(elementType == CSharpTokens.LBRACE)
		{
			if(myCustomSettings.get(CSharpCodeStyle.KEEP_AUTO_PROPERTY_IN_ONE_LINE) && CSharpFormattingUtil.isAutoAccessorOwner(parentPsi))
			{
				return Wrap.createWrap(WrapType.NONE, true);
			}

			int braceStyle = myCodeStyleSettings.BRACE_STYLE;
			if(parentPsi instanceof CSharpTypeDeclaration)
			{
				braceStyle = myCodeStyleSettings.CLASS_BRACE_STYLE;
			}
			else if(parentPsi instanceof CSharpNamespaceDeclaration)
			{
				braceStyle = myCustomSettings.get(CSharpCodeStyle.NAMESPACE_BRACE_STYLE).intValue();
			}
			else if(parentPsi instanceof CSharpPropertyDeclaration)
			{
				braceStyle = myCustomSettings.get(CSharpCodeStyle.PROPERTY_BRACE_STYLE).intValue();
			}
			else if(parentPsi instanceof CSharpEventDeclaration)
			{
				braceStyle = myCustomSettings.get(CSharpCodeStyle.EVENT_BRACE_STYLE).intValue();
			}
			else if(parentPsi instanceof CSharpIndexMethodDeclaration)
			{
				braceStyle = myCustomSettings.get(CSharpCodeStyle.INDEX_METHOD_BRACE_STYLE).intValue();
			}
			else if(parentPsi instanceof CSharpBlockStatementImpl)
			{
				if(PsiUtilCore.getElementType(parentPsi.getParent()) == CSharpElements.STATEMENT_METHOD_BODY)
				{
					braceStyle = myCodeStyleSettings.METHOD_BRACE_STYLE;
				}
				else
				{
					braceStyle = myCodeStyleSettings.BRACE_STYLE;
				}
			}
			else if(parentPsi instanceof CSharpImplicitArrayInitializationExpressionImpl ||
					parentPsi instanceof CSharpArrayInitializerImpl ||
					parentPsi instanceof CSharpArrayInitializerCompositeValueImpl)
			{
				braceStyle = myCodeStyleSettings.ARRAY_INITIALIZER_LBRACE_ON_NEXT_LINE ? CommonCodeStyleSettings.NEXT_LINE : CommonCodeStyleSettings
						.END_OF_LINE;
			}

			switch(braceStyle)
			{
				case CommonCodeStyleSettings.NEXT_LINE:
					return Wrap.createWrap(WrapType.ALWAYS, true);
				case CommonCodeStyleSettings.NEXT_LINE_IF_WRAPPED:
					return Wrap.createWrap(WrapType.NORMAL, true);
				default:
					return Wrap.createWrap(WrapType.NONE, true);
			}
		}

		if(elementType == CSharpTokens.RBRACE)
		{
			if(parentPsi instanceof CSharpImplicitArrayInitializationExpressionImpl ||
					parentPsi instanceof CSharpArrayInitializerCompositeValueImpl ||
					parentPsi instanceof CSharpArrayInitializerImpl)
			{
				if(myCodeStyleSettings.ARRAY_INITIALIZER_RBRACE_ON_NEXT_LINE)
				{
					return Wrap.createWrap(WrapType.ALWAYS, true);
				}
				return Wrap.createWrap(WrapType.NONE, true);
			}

			if(CSharpFormattingUtil.isAutoAccessorOwner(parentPsi))
			{
				if(myCustomSettings.get(CSharpCodeStyle.KEEP_AUTO_PROPERTY_IN_ONE_LINE))
				{
					return Wrap.createWrap(WrapType.NONE, true);
				}
			}
			return Wrap.createWrap(WrapType.ALWAYS, true);
		}

		if(psi instanceof CSharpArrayInitializerValue)
		{
			return arrayValueWrap;
		}

		if(elementType == CSharpElements.XACCESSOR)
		{
			if(CSharpFormattingUtil.isAutoAccessorOwner(parentPsi) && myCustomSettings.get(CSharpCodeStyle.KEEP_AUTO_PROPERTY_IN_ONE_LINE))
			{
				return Wrap.createWrap(WrapType.NONE, true);
			}
			else
			{
				return Wrap.createWrap(WrapType.ALWAYS, true);
			}
		}

		if(elementType == CSharpElements.ENUM_CONSTANT_DECLARATION)
		{
			return Wrap.createWrap(WrapType.ALWAYS, true);
		}

		if(psi instanceof CSharpFieldOrPropertySet && !(parentPsi instanceof CSharpCallArgumentList))
		{
			return Wrap.createWrap(WrapType.ALWAYS, true);
		}

		if(psi instanceof DotNetStatement && parentPsi instanceof CSharpBlockStatementImpl && ((CSharpBlockStatementImpl) parentPsi).getStatements()
				[0] == psi)
		{
			return Wrap.createWrap(WrapType.ALWAYS, true);
		}

		if(elementType == CSharpTokens.ELSE_KEYWORD)
		{
			if(myCodeStyleSettings.ELSE_ON_NEW_LINE)
			{
				return Wrap.createWrap(WrapType.ALWAYS, true);
			}
		}
		return null;
	}
}
