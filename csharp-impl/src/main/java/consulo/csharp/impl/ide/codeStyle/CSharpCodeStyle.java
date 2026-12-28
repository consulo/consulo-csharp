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
package consulo.csharp.impl.ide.codeStyle;

import consulo.csharp.impl.localize.CSharpCodeStyleLocalize;
import consulo.csharp.lang.CSharpLanguage;
import consulo.language.codeStyle.BraceStyle;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.property.CodeStyleChoices;
import consulo.language.codeStyle.property.CodeStyleProperty;
import consulo.language.codeStyle.property.CodeStylePropertyGroup;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.language.codeStyle.property.StandardCodeStyle;

/**
 * The options of the formatter only C# has.
 *
 * @author VISTALL
 * @since 2026-12-28
 */
public final class CSharpCodeStyle {
    public static final CodeStylePropertyGroup GROUP = CodeStylePropertyGroup.create("csharp-settings");

    public static final CodeStyleProperty<Boolean> SPACE_BEFORE_FOREACH_PARENTHESES = GROUP.bool("SPACE_BEFORE_FOREACH_PARENTHESES")
        .title(CSharpCodeStyleLocalize.optionSpaceBeforeForeachParentheses())
        .section(StandardCodeStyle.SPACE_BEFORE_IF_PARENTHESES.getSection())
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_BEFORE_USING_PARENTHESES = GROUP.bool("SPACE_BEFORE_USING_PARENTHESES")
        .title(CSharpCodeStyleLocalize.optionSpaceBeforeUsingParentheses())
        .section(StandardCodeStyle.SPACE_BEFORE_IF_PARENTHESES.getSection())
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_BEFORE_LOCK_PARENTHESES = GROUP.bool("SPACE_BEFORE_LOCK_PARENTHESES")
        .title(CSharpCodeStyleLocalize.optionSpaceBeforeLockParentheses())
        .section(StandardCodeStyle.SPACE_BEFORE_IF_PARENTHESES.getSection())
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_BEFORE_FIXED_PARENTHESES = GROUP.bool("SPACE_BEFORE_FIXED_PARENTHESES")
        .title(CSharpCodeStyleLocalize.optionSpaceBeforeFixedParentheses())
        .section(StandardCodeStyle.SPACE_BEFORE_IF_PARENTHESES.getSection())
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_BEFORE_NAMESPACE_LBRACE = GROUP.bool("SPACE_BEFORE_NAMESPACE_LBRACE")
        .title(CSharpCodeStyleLocalize.optionSpaceBeforeNamespaceLbrace())
        .section(StandardCodeStyle.SPACE_BEFORE_CLASS_LBRACE.getSection())
        .defaultValue(true)
        .externalName("space_before_namespace_left_brace")
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_BEFORE_PROPERTY_LBRACE = GROUP.bool("SPACE_BEFORE_PROPERTY_LBRACE")
        .title(CSharpCodeStyleLocalize.optionSpaceBeforePropertyLbrace())
        .section(StandardCodeStyle.SPACE_BEFORE_CLASS_LBRACE.getSection())
        .defaultValue(true)
        .externalName("space_before_property_left_brace")
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_BEFORE_INDEX_METHOD_LBRACE = GROUP.bool("SPACE_BEFORE_INDEX_METHOD_LBRACE")
        .title(CSharpCodeStyleLocalize.optionSpaceBeforeIndexMethodLbrace())
        .section(StandardCodeStyle.SPACE_BEFORE_CLASS_LBRACE.getSection())
        .defaultValue(true)
        .externalName("space_before_index_method_left_brace")
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_BEFORE_EVENT_LBRACE = GROUP.bool("SPACE_BEFORE_EVENT_LBRACE")
        .title(CSharpCodeStyleLocalize.optionSpaceBeforeEventLbrace())
        .section(StandardCodeStyle.SPACE_BEFORE_CLASS_LBRACE.getSection())
        .defaultValue(true)
        .externalName("space_before_event_left_brace")
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_BEFORE_FOREACH_LBRACE = GROUP.bool("SPACE_BEFORE_FOREACH_LBRACE")
        .title(CSharpCodeStyleLocalize.optionSpaceBeforeForeachLbrace())
        .section(StandardCodeStyle.SPACE_BEFORE_CLASS_LBRACE.getSection())
        .defaultValue(true)
        .externalName("space_before_foreach_left_brace")
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_BEFORE_UNSAFE_LBRACE = GROUP.bool("SPACE_BEFORE_UNSAFE_LBRACE")
        .title(CSharpCodeStyleLocalize.optionSpaceBeforeUnsafeLbrace())
        .section(StandardCodeStyle.SPACE_BEFORE_CLASS_LBRACE.getSection())
        .defaultValue(true)
        .externalName("space_before_unsafe_left_brace")
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_BEFORE_USING_LBRACE = GROUP.bool("SPACE_BEFORE_USING_LBRACE")
        .title(CSharpCodeStyleLocalize.optionSpaceBeforeUsingLbrace())
        .section(StandardCodeStyle.SPACE_BEFORE_CLASS_LBRACE.getSection())
        .defaultValue(true)
        .externalName("space_before_using_left_brace")
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_BEFORE_LOCK_LBRACE = GROUP.bool("SPACE_BEFORE_LOCK_LBRACE")
        .title(CSharpCodeStyleLocalize.optionSpaceBeforeLockLbrace())
        .section(StandardCodeStyle.SPACE_BEFORE_CLASS_LBRACE.getSection())
        .defaultValue(true)
        .externalName("space_before_lock_left_brace")
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_BEFORE_FIXED_LBRACE = GROUP.bool("SPACE_BEFORE_FIXED_LBRACE")
        .title(CSharpCodeStyleLocalize.optionSpaceBeforeFixedLbrace())
        .section(StandardCodeStyle.SPACE_BEFORE_CLASS_LBRACE.getSection())
        .defaultValue(true)
        .externalName("space_before_fixed_left_brace")
        .build();

    public static final CodeStyleProperty<BraceStyle> NAMESPACE_BRACE_STYLE =
        GROUP.choice("NAMESPACE_BRACE_STYLE", CodeStyleChoices.BRACE_PLACEMENT)
            .title(CSharpCodeStyleLocalize.optionNamespaceBraceStyle())
            .section(StandardCodeStyle.BRACE_STYLE.getSection())
            .build();

    public static final CodeStyleProperty<BraceStyle> PROPERTY_BRACE_STYLE =
        GROUP.choice("PROPERTY_BRACE_STYLE", CodeStyleChoices.BRACE_PLACEMENT)
            .title(CSharpCodeStyleLocalize.optionPropertyBraceStyle())
            .section(StandardCodeStyle.BRACE_STYLE.getSection())
            .build();

    public static final CodeStyleProperty<BraceStyle> INDEX_METHOD_BRACE_STYLE =
        GROUP.choice("INDEX_METHOD_BRACE_STYLE", CodeStyleChoices.BRACE_PLACEMENT)
            .title(CSharpCodeStyleLocalize.optionIndexMethodBraceStyle())
            .section(StandardCodeStyle.BRACE_STYLE.getSection())
            .build();

    public static final CodeStyleProperty<BraceStyle> EVENT_BRACE_STYLE =
        GROUP.choice("EVENT_BRACE_STYLE", CodeStyleChoices.BRACE_PLACEMENT)
            .title(CSharpCodeStyleLocalize.optionEventBraceStyle())
            .section(StandardCodeStyle.BRACE_STYLE.getSection())
            .build();

    public static final CodeStyleProperty<Boolean> KEEP_AUTO_PROPERTY_IN_ONE_LINE = GROUP.bool("KEEP_AUTO_PROPERTY_IN_ONE_LINE")
        .title(CSharpCodeStyleLocalize.optionKeepAutoPropertyInOneLine())
        .section(StandardCodeStyle.KEEP_LINE_BREAKS.getSection())
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<Boolean> PREPROCESSOR_DIRECTIVES_AT_FIRST_COLUMN =
        GROUP.bool("PREPROCESSOR_DIRECTIVES_AT_FIRST_COLUMN")
            .title(CSharpCodeStyleLocalize.optionPreprocessorDirectivesAtFirstColumn())
            .defaultValue(true)
            .build();

    private CSharpCodeStyle() {
    }

    public static CodeStyleValues of(CodeStyleSettings settings) {
        return settings.getValues(CSharpLanguage.INSTANCE);
    }
}
