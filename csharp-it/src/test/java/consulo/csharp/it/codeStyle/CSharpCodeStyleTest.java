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
package consulo.csharp.it.codeStyle;

import consulo.application.ReadAction;
import consulo.application.WriteAction;
import consulo.application.internal.TransferredWriteActionService;
import consulo.csharp.impl.ide.codeStyle.CSharpCodeStyle;
import consulo.csharp.lang.CSharpLanguage;
import consulo.csharp.lang.impl.ide.codeStyle.CSharpCodeGenerationStyle;
import consulo.it.AllowLogError;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.codeStyle.BraceStyle;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.CodeStyleSettingsManager;
import consulo.language.codeStyle.internal.state.CodeStyleSchemeState;
import consulo.language.codeStyle.internal.state.CodeStyleXml;
import consulo.language.codeStyle.property.CodeStyleDescription;
import consulo.language.codeStyle.property.CodeStyleProperty;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import consulo.undoRedo.CommandProcessor;
import consulo.util.jdom.JDOMUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.StringReader;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The code style of C#, from the saved state to the formatted text.
 *
 * @author VISTALL
 * @since 2026-12-28
 */
@ExtendWith(HeadlessProjectExtension.class)
public class CSharpCodeStyleTest {
    /**
     * As the versions before the properties have written it.
     */
    private static final String OLD_XML = """
        <value version="173">
          <csharp-settings>
            <option name="NAMESPACE_BRACE_STYLE" value="2" />
            <option name="SPACE_BEFORE_LOCK_PARENTHESES" value="false" />
          </csharp-settings>
          <csharp-code-generation-settings>
            <option name="FIELD_PREFIX" value="my" />
            <option name="USE_LANGUAGE_DATA_TYPES" value="false" />
          </csharp-code-generation-settings>
          <codeStyleSettings language="C#">
            <option name="BRACE_STYLE" value="2" />
            <option name="SPACE_AROUND_LAMBDA_ARROW" value="false" />
            <indentOptions>
              <option name="INDENT_SIZE" value="3" />
            </indentOptions>
          </codeStyleSettings>
        </value>
        """;

    private static int ourFileCount;

    @Test
    public void oldSettingsAreRead() throws Exception {
        CodeStyleSettings settings = new CodeStyleSettings();
        settings.loadState(CodeStyleXml.readScheme(JDOMUtil.load(new StringReader(OLD_XML))));
        CodeStyleValues values = settings.getValues(CSharpLanguage.INSTANCE);
        assertThat(values.get(CSharpCodeStyle.NAMESPACE_BRACE_STYLE)).isEqualTo(BraceStyle.NextLine);
        assertThat(values.get(CSharpCodeStyle.SPACE_BEFORE_LOCK_PARENTHESES)).isFalse();
        assertThat(values.get(CSharpCodeStyle.SPACE_BEFORE_USING_PARENTHESES)).isTrue();
        assertThat(values.get(CSharpCodeGenerationStyle.FIELD_PREFIX)).isEqualTo("my");
        assertThat(values.get(CSharpCodeGenerationStyle.USE_LANGUAGE_DATA_TYPES)).isFalse();
        assertThat(values.get(StandardCodeStyle.BRACE_STYLE)).isEqualTo(BraceStyle.NextLine);
        assertThat(values.get(StandardCodeStyle.SPACE_AROUND_LAMBDA_ARROW)).isFalse();
        assertThat(values.get(StandardCodeStyle.INDENT_SIZE)).isEqualTo(3);

        CodeStyleSchemeState state = settings.getState();
        assertThat(state.xml).as("nothing is left as xml").isNull();
        CodeStyleSettings again = new CodeStyleSettings();
        again.loadState(state);
        assertThat(again).isEqualTo(settings);
    }

    @Test
    public void nothingIsWrittenForDefaults() {
        CodeStyleSchemeState state = new CodeStyleSettings().getState();
        assertThat(state.getGroup("csharp-settings")).isNull();
        assertThat(state.getGroup("csharp-code-generation-settings")).isNull();
        assertThat(state.getLanguage("C#")).isNull();
    }

    /**
     * Options which are on the page, and what they do.
     */
    static Stream<Arguments> options() {
        return Stream.of(
            Arguments.of("METHOD_BRACE_STYLE", "next_line", """
                class Dune {
                    void Move(int a) {
                        a = a << 1;
                    }
                }
                """, """
                class Dune {
                    void Move(int a)
                    {
                        a = a << 1;
                    }
                }
                """),
            Arguments.of("SPACE_BEFORE_METHOD_LBRACE", "false", """
                class Dune {
                    void Move(int a) {
                        a = a << 1;
                    }
                }
                """, """
                class Dune {
                    void Move(int a){
                        a = a << 1;
                    }
                }
                """),
            Arguments.of("SPACE_BEFORE_METHOD_PARENTHESES", "true", """
                class Dune {
                    void Move(int a) {
                        a = a << 1;
                    }
                }
                """, """
                class Dune {
                    void Move (int a) {
                        a = a << 1;
                    }
                }
                """),
            Arguments.of("SPACE_AROUND_SHIFT_OPERATORS", "false", """
                class Dune {
                    void Move(int a) {
                        a = a << 1;
                    }
                }
                """, """
                class Dune {
                    void Move(int a) {
                        a = a<<1;
                    }
                }
                """),
            Arguments.of("SPACE_AROUND_ASSIGNMENT_OPERATORS", "false", """
                class Dune {
                    void Move(int a) {
                        a &= 1;
                    }
                }
                """, """
                class Dune {
                    void Move(int a) {
                        a&=1;
                    }
                }
                """),
            Arguments.of("SPACE_AROUND_UNARY_OPERATOR", "true", """
                class Dune {
                    bool Is(bool a) {
                        return !a;
                    }
                }
                """, """
                class Dune {
                    bool Is(bool a) {
                        return ! a;
                    }
                }
                """),
            Arguments.of("SPACE_BEFORE_METHOD_CALL_PARENTHESES", "true", """
                class Dune {
                    int Get(int[] a) {
                        return Get(a) + a[0];
                    }
                }
                """, """
                class Dune {
                    int Get(int[] a) {
                        return Get (a) + a[0];
                    }
                }
                """),
            Arguments.of("SPACE_WITHIN_METHOD_CALL_PARENTHESES", "true", """
                class Dune {
                    int Get(int a) {
                        return Get(a) + Get();
                    }
                }
                """, """
                class Dune {
                    int Get(int a) {
                        return Get( a ) + Get();
                    }
                }
                """),
            Arguments.of("SPACE_AROUND_LAMBDA_ARROW", "false", """
                class Dune {
                    int Size() => 1;
                }
                """, """
                class Dune {
                    int Size()=>1;
                }
                """),
            Arguments.of("INDEX_METHOD_BRACE_STYLE", "next_line", """
                class Dune {
                    public int this[int i] { get; set; }
                }
                """, """
                class Dune {
                    public int this[int i] { get; set; }
                }
                """),
            Arguments.of("SPACE_BEFORE_LOCK_PARENTHESES", "false", """
                class Dune {
                    void Move() {
                        lock (this) {
                        }
                    }
                }
                """, """
                class Dune {
                    void Move() {
                        lock(this) {
                        }
                    }
                }
                """),
            Arguments.of("SPACE_BEFORE_METHOD_LBRACE", "false", """
                class Dune {
                #if DUNE
                    void Move(int a)
                #else
                    void Move(long a)
                #endif
                    {
                    }
                }
                """, """
                class Dune {
                #if DUNE
                    void Move(int a)
                #else
                    void Move(long a)
                #endif
                    {
                    }
                }
                """),
            Arguments.of("SPACE_BEFORE_IF_LBRACE", "false", """
                class Dune {
                    void Move(int a) {
                        if (a == 1)
                #pragma warning disable CS0618
                        {
                        }
                    }
                }
                """, """
                class Dune {
                    void Move(int a) {
                        if (a == 1)
                #pragma warning disable CS0618
                        {
                        }
                    }
                }
                """),
            Arguments.of("KEEP_BLANK_LINES_BEFORE_RBRACE", "0", """
                class Dune {
                    void Move() {
                        Move();
                        // todo


                    }
                }
                """, """
                class Dune {
                    void Move() {
                        Move();
                        // todo
                    }
                }
                """)
        );
    }

    @ParameterizedTest(name = "{0}={1}")
    @MethodSource("options")
    // the injectors of literals and comments need modules which are not there in a test
    @AllowLogError("consulo.component.internal.NewExtensionPointImpl")
    public void optionIsUsed(String name, String value, String before, String after, CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = new CodeStyleSettings();
        assertThat(format(fixture, before, settings)).as("with the defaults").isEqualTo(before);

        CodeStyleProperty<?> property = StandardCodeStyle.GROUP.findProperty(name);
        if (property == null) {
            property = CSharpCodeStyle.GROUP.findProperty(name);
        }
        assertThat(property).as(name).isNotNull();
        assertThat(property.setFromText(settings.getValues(CSharpLanguage.INSTANCE), value)).as(value).isTrue();
        assertThat(isOnPage(property)).as("on a page").isTrue();
        assertThat(format(fixture, before, settings)).isEqualTo(after);
    }

    private static boolean isOnPage(CodeStyleProperty<?> property) {
        return CodeStyleDescription.forLanguage(CSharpLanguage.INSTANCE).getPages().stream()
            .flatMap(page -> page.getSections().stream())
            .flatMap(section -> section.getRows().stream())
            .anyMatch(row -> row.property() == property);
    }

    private static String format(CodeInsightTestFixture fixture, String text, CodeStyleSettings settings) throws Exception {
        Project project = fixture.getProject();
        PsiFile file = fixture.addFileToProject("src/f" + ourFileCount++ + "/Dune.cs", text);
        CodeStyleSettingsManager manager = CodeStyleSettingsManager.getInstance(project);
        manager.setTemporarySettings(settings);
        try {
            WriteAction.run(() -> project.getApplication()
                .getInstance(TransferredWriteActionService.class)
                .runOnEdtWithTransferredWriteActionAndWait(() -> CommandProcessor.getInstance().newCommand().project(project)
                    .run(() -> CodeStyleManager.getInstance(project).reformatText(file, 0, file.getTextLength()))));
        }
        finally {
            manager.dropTemporarySettings();
        }
        return ReadAction.compute(() -> PsiDocumentManager.getInstance(project).getDocument(file).getText());
    }
}
