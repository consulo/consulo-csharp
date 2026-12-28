/*
 * Copyright 2013-2026 consulo.io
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
package consulo.csharp.lang.impl.ide.codeStyle;

import consulo.annotation.access.RequiredReadAction;
import consulo.csharp.api.localize.CSharpLocalize;
import consulo.csharp.lang.CSharpLanguage;
import consulo.language.codeStyle.CodeStyle;
import consulo.language.codeStyle.property.CodeStyleProperty;
import consulo.language.codeStyle.property.CodeStylePropertyGroup;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.project.Project;

/**
 * The options of the code style for the code which is generated.
 *
 * @author VISTALL
 * @since 2026-12-28
 */
public final class CSharpCodeGenerationStyle {
    public static final CodeStylePropertyGroup GROUP = CodeStylePropertyGroup.create("csharp-code-generation-settings");

    public static final CodeStyleProperty<String> FIELD_PREFIX = GROUP.string("FIELD_PREFIX")
        .title(CSharpLocalize.codeStyleOptionFieldPrefix())
        .section(CSharpLocalize.codeStyleSectionNaming())
        .build();

    public static final CodeStyleProperty<String> FIELD_SUFFIX = GROUP.string("FIELD_SUFFIX")
        .title(CSharpLocalize.codeStyleOptionFieldSuffix())
        .section(CSharpLocalize.codeStyleSectionNaming())
        .build();

    public static final CodeStyleProperty<String> STATIC_FIELD_PREFIX = GROUP.string("STATIC_FIELD_PREFIX")
        .title(CSharpLocalize.codeStyleOptionStaticFieldPrefix())
        .section(CSharpLocalize.codeStyleSectionNaming())
        .build();

    public static final CodeStyleProperty<String> STATIC_FIELD_SUFFIX = GROUP.string("STATIC_FIELD_SUFFIX")
        .title(CSharpLocalize.codeStyleOptionStaticFieldSuffix())
        .section(CSharpLocalize.codeStyleSectionNaming())
        .build();

    public static final CodeStyleProperty<String> PROPERTY_PREFIX = GROUP.string("PROPERTY_PREFIX")
        .title(CSharpLocalize.codeStyleOptionPropertyPrefix())
        .section(CSharpLocalize.codeStyleSectionNaming())
        .build();

    public static final CodeStyleProperty<String> PROPERTY_SUFFIX = GROUP.string("PROPERTY_SUFFIX")
        .title(CSharpLocalize.codeStyleOptionPropertySuffix())
        .section(CSharpLocalize.codeStyleSectionNaming())
        .build();

    public static final CodeStyleProperty<String> STATIC_PROPERTY_PREFIX = GROUP.string("STATIC_PROPERTY_PREFIX")
        .title(CSharpLocalize.codeStyleOptionStaticPropertyPrefix())
        .section(CSharpLocalize.codeStyleSectionNaming())
        .build();

    public static final CodeStyleProperty<String> STATIC_PROPERTY_SUFFIX = GROUP.string("STATIC_PROPERTY_SUFFIX")
        .title(CSharpLocalize.codeStyleOptionStaticPropertySuffix())
        .section(CSharpLocalize.codeStyleSectionNaming())
        .build();

    /**
     * {@code string} or {@code System.String}
     */
    public static final CodeStyleProperty<Boolean> USE_LANGUAGE_DATA_TYPES = GROUP.bool("USE_LANGUAGE_DATA_TYPES")
        .title(CSharpLocalize.codeStyleOptionUseLanguageDataTypes())
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<Boolean> USE_VAR_FOR_EXTRACT_LOCAL_VARIABLE = GROUP.bool("USE_VAR_FOR_EXTRACT_LOCAL_VARIABLE")
        .title(CSharpLocalize.codeStyleOptionUseVarForExtractLocalVariable())
        .defaultValue(true)
        .build();

    private CSharpCodeGenerationStyle() {
    }

    /**
     * @return the options for the file of the element
     */
    @RequiredReadAction
    public static CodeStyleValues of(PsiElement element) {
        PsiFile file = element.getContainingFile();
        return file == null ? of(element.getProject()) : CodeStyle.getSettings(file).getValues(CSharpLanguage.INSTANCE);
    }

    /**
     * @return the options of the project, for code which has no file yet
     */
    public static CodeStyleValues of(Project project) {
        return CodeStyle.getSettings(project).getValues(CSharpLanguage.INSTANCE);
    }

    public static String getPrefix(CodeStyleValues values, boolean isProperty, boolean isStatic) {
        CodeStyleProperty<String> property = isProperty
            ? isStatic ? STATIC_PROPERTY_PREFIX : PROPERTY_PREFIX
            : isStatic ? STATIC_FIELD_PREFIX : FIELD_PREFIX;
        return values.get(property).trim();
    }

    public static String getSuffix(CodeStyleValues values, boolean isProperty, boolean isStatic) {
        CodeStyleProperty<String> property = isProperty
            ? isStatic ? STATIC_PROPERTY_SUFFIX : PROPERTY_SUFFIX
            : isStatic ? STATIC_FIELD_SUFFIX : FIELD_SUFFIX;
        return values.get(property).trim();
    }
}
