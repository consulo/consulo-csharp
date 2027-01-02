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

package consulo.csharp.impl.ide.codeInsight.actions;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.csharp.impl.intention.localize.CSharpIntentionLocalize;
import consulo.csharp.lang.CSharpLanguage;
import consulo.csharp.lang.psi.CSharpModifier;
import consulo.dotnet.psi.DotNetModifier;
import consulo.dotnet.psi.DotNetModifierListOwner;
import consulo.language.Language;
import consulo.localize.LocalizeValue;

/**
 * @author VISTALL
 * @since 31.08.14
 */
@ExtensionImpl
public class AddProtectedModifierFix extends AddAccessModifierFix
{
	@Override
	public String getId()
	{
		return "csharp.add.protected.modifier";
	}

	@Override
	public Language getLanguage()
	{
		return CSharpLanguage.INSTANCE;
	}

	@Override
	public LocalizeValue[] getGroupPath()
	{
		return new LocalizeValue[0];
	}

	@Override
	public LocalizeValue getDescription()
	{
		return CSharpIntentionLocalize.addProtectedModifierDescription();
	}

	public AddProtectedModifierFix()
	{
		super(CSharpModifier.PROTECTED);
	}

	@RequiredReadAction
	@Override
	protected boolean hasModifiers(DotNetModifierListOwner owner)
	{
		if(owner.hasModifier(CSharpModifier.PROTECTED) && owner.hasModifier(DotNetModifier.INTERNAL))
		{
			//if we have protected internal - it not our, return true
			return false;
		}
		return super.hasModifiers(owner);
	}
}
