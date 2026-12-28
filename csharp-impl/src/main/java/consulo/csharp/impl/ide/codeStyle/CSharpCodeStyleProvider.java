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

import consulo.annotation.component.ExtensionImpl;
import consulo.csharp.impl.localize.CSharpCodeStyleLocalize;
import consulo.csharp.lang.CSharpFileType;
import consulo.csharp.lang.CSharpLanguage;
import consulo.csharp.lang.impl.ide.codeStyle.CSharpCodeGenerationStyle;
import consulo.language.Language;
import consulo.language.codeStyle.property.CodeStyleDescription;
import consulo.language.codeStyle.property.LanguageCodeStyleProvider;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.language.codeStyle.property.StandardCodeStylePages;
import consulo.language.codeStyle.property.StandardIndents;

/**
 * @author VISTALL
 * @since 2026-12-28
 */
@ExtensionImpl
public class CSharpCodeStyleProvider implements LanguageCodeStyleProvider {
    @Override
    public Language getLanguage() {
        return CSharpLanguage.INSTANCE;
    }

    @Override
    public void describe(CodeStyleDescription description) {
        description.group(CSharpCodeStyle.GROUP).group(CSharpCodeGenerationStyle.GROUP);

        description.indents(StandardIndents.SMART).add(CSharpCodeStyle.PREPROCESSOR_DIRECTIVES_AT_FIRST_COLUMN);
        description.page(StandardCodeStylePages.INDENTS).sample(CSharpCodeStyleLocalize.codestyleIndents(), CSharpFileType.INSTANCE);

        describeSpaces(description);
        describeBlankLines(description);
        describeWrapping(description);
        describeCodeGeneration(description);
    }

    private static void describeSpaces(CodeStyleDescription description) {
        description.page(StandardCodeStylePages.SPACES)
            .sample(CSharpCodeStyleLocalize.codestyleSpaces(), CSharpFileType.INSTANCE)
            .add(
                StandardCodeStyle.SPACE_BEFORE_METHOD_PARENTHESES,
                StandardCodeStyle.SPACE_BEFORE_METHOD_CALL_PARENTHESES,
                StandardCodeStyle.SPACE_BEFORE_IF_PARENTHESES,
                CSharpCodeStyle.SPACE_BEFORE_FOREACH_PARENTHESES,
                StandardCodeStyle.SPACE_BEFORE_FOR_PARENTHESES,
                StandardCodeStyle.SPACE_BEFORE_WHILE_PARENTHESES,
                StandardCodeStyle.SPACE_BEFORE_SWITCH_PARENTHESES,
                StandardCodeStyle.SPACE_BEFORE_CATCH_PARENTHESES,
                CSharpCodeStyle.SPACE_BEFORE_USING_PARENTHESES,
                CSharpCodeStyle.SPACE_BEFORE_LOCK_PARENTHESES,
                CSharpCodeStyle.SPACE_BEFORE_FIXED_PARENTHESES,
                StandardCodeStyle.SPACE_AROUND_ASSIGNMENT_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_LOGICAL_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_EQUALITY_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_RELATIONAL_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_BITWISE_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_ADDITIVE_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_MULTIPLICATIVE_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_SHIFT_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_UNARY_OPERATOR,
                StandardCodeStyle.SPACE_AROUND_LAMBDA_ARROW,
                CSharpCodeStyle.SPACE_BEFORE_NAMESPACE_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_CLASS_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_METHOD_LBRACE,
                CSharpCodeStyle.SPACE_BEFORE_PROPERTY_LBRACE,
                CSharpCodeStyle.SPACE_BEFORE_INDEX_METHOD_LBRACE,
                CSharpCodeStyle.SPACE_BEFORE_EVENT_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_IF_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_ELSE_LBRACE,
                CSharpCodeStyle.SPACE_BEFORE_FOREACH_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_FOR_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_WHILE_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_SWITCH_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_TRY_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_CATCH_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_FINALLY_LBRACE,
                CSharpCodeStyle.SPACE_BEFORE_USING_LBRACE,
                CSharpCodeStyle.SPACE_BEFORE_LOCK_LBRACE,
                CSharpCodeStyle.SPACE_BEFORE_FIXED_LBRACE,
                CSharpCodeStyle.SPACE_BEFORE_UNSAFE_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_ELSE_KEYWORD,
                StandardCodeStyle.SPACE_WITHIN_BRACKETS,
                StandardCodeStyle.SPACE_WITHIN_METHOD_PARENTHESES,
                StandardCodeStyle.SPACE_WITHIN_METHOD_CALL_PARENTHESES,
                StandardCodeStyle.SPACE_AFTER_COMMA_IN_TYPE_ARGUMENTS,
                StandardCodeStyle.SPACE_BEFORE_COMMA,
                StandardCodeStyle.SPACE_AFTER_COMMA,
                StandardCodeStyle.SPACE_BEFORE_SEMICOLON,
                StandardCodeStyle.SPACE_AFTER_SEMICOLON
            );
    }

    private static void describeBlankLines(CodeStyleDescription description) {
        description.page(StandardCodeStylePages.BLANK_LINES)
            .sample(CSharpCodeStyleLocalize.codestyleBlanklines(), CSharpFileType.INSTANCE)
            .add(
                StandardCodeStyle.KEEP_BLANK_LINES_IN_DECLARATIONS,
                StandardCodeStyle.KEEP_BLANK_LINES_IN_CODE,
                StandardCodeStyle.KEEP_BLANK_LINES_BEFORE_RBRACE,
                StandardCodeStyle.BLANK_LINES_AROUND_FIELD,
                StandardCodeStyle.BLANK_LINES_AROUND_METHOD
            );
    }

    private static void describeWrapping(CodeStyleDescription description) {
        description.page(StandardCodeStylePages.WRAPPING)
            .sample(CSharpCodeStyleLocalize.codestyleWrapping(), CSharpFileType.INSTANCE)
            .add(
                StandardCodeStyle.RIGHT_MARGIN,
                StandardCodeStyle.VISUAL_GUIDES,
                StandardCodeStyle.WRAP_ON_TYPING,
                StandardCodeStyle.WRAP_LONG_LINES,
                StandardCodeStyle.KEEP_LINE_BREAKS,
                StandardCodeStyle.KEEP_FIRST_COLUMN_COMMENT,
                CSharpCodeStyle.KEEP_AUTO_PROPERTY_IN_ONE_LINE,
                CSharpCodeStyle.NAMESPACE_BRACE_STYLE,
                StandardCodeStyle.CLASS_BRACE_STYLE,
                StandardCodeStyle.METHOD_BRACE_STYLE,
                CSharpCodeStyle.PROPERTY_BRACE_STYLE,
                CSharpCodeStyle.INDEX_METHOD_BRACE_STYLE,
                CSharpCodeStyle.EVENT_BRACE_STYLE,
                StandardCodeStyle.BRACE_STYLE,
                StandardCodeStyle.ELSE_ON_NEW_LINE,
                StandardCodeStyle.BINARY_OPERATION_SIGN_ON_NEXT_LINE,
                StandardCodeStyle.ARRAY_INITIALIZER_WRAP,
                StandardCodeStyle.ARRAY_INITIALIZER_LBRACE_ON_NEXT_LINE,
                StandardCodeStyle.ARRAY_INITIALIZER_RBRACE_ON_NEXT_LINE
            );
    }

    private static void describeCodeGeneration(CodeStyleDescription description) {
        description.page(StandardCodeStylePages.CODE_GENERATION)
            .add(
                CSharpCodeGenerationStyle.USE_LANGUAGE_DATA_TYPES,
                CSharpCodeGenerationStyle.USE_VAR_FOR_EXTRACT_LOCAL_VARIABLE,
                CSharpCodeGenerationStyle.FIELD_PREFIX,
                CSharpCodeGenerationStyle.FIELD_SUFFIX,
                CSharpCodeGenerationStyle.STATIC_FIELD_PREFIX,
                CSharpCodeGenerationStyle.STATIC_FIELD_SUFFIX,
                CSharpCodeGenerationStyle.PROPERTY_PREFIX,
                CSharpCodeGenerationStyle.PROPERTY_SUFFIX,
                CSharpCodeGenerationStyle.STATIC_PROPERTY_PREFIX,
                CSharpCodeGenerationStyle.STATIC_PROPERTY_SUFFIX,
                StandardCodeStyle.LINE_COMMENT_AT_FIRST_COLUMN,
                StandardCodeStyle.LINE_COMMENT_ADD_SPACE,
                StandardCodeStyle.BLOCK_COMMENT_AT_FIRST_COLUMN
            );
    }
}
