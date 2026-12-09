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
package consulo.csharp.impl.ide.navigation;

import consulo.annotation.component.ExtensionImpl;
import consulo.content.scope.SearchScope;
import consulo.csharp.lang.impl.psi.stub.index.CSharpIndexKeys;
import consulo.dotnet.psi.DotNetEventDeclaration;
import consulo.dotnet.psi.DotNetFieldDeclaration;
import consulo.dotnet.psi.DotNetLikeMethodDeclaration;
import consulo.dotnet.psi.DotNetPropertyDeclaration;
import consulo.ide.navigation.GotoSymbolContributor;
import consulo.language.psi.search.FindSymbolParameters;
import consulo.language.psi.stub.IdFilter;
import consulo.language.psi.stub.StubIndex;
import consulo.navigation.NavigationItem;
import consulo.project.Project;
import consulo.project.content.scope.ProjectAwareSearchScope;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;

/**
 * @author VISTALL
 * @since 2013-12-21
 */
@ExtensionImpl
public class CSharpSymbolNameContributor implements GotoSymbolContributor {
    @Override
    public void processNames(Predicate<String> stringProcessor, SearchScope searchScope, @Nullable IdFilter idFilter) {
        ProjectAwareSearchScope projectSearchScope = (ProjectAwareSearchScope) searchScope;
        StubIndex.getInstance().processAllKeys(CSharpIndexKeys.METHOD_INDEX, stringProcessor, projectSearchScope, idFilter);
        StubIndex.getInstance().processAllKeys(CSharpIndexKeys.EVENT_INDEX, stringProcessor, projectSearchScope, idFilter);
        StubIndex.getInstance().processAllKeys(CSharpIndexKeys.PROPERTY_INDEX, stringProcessor, projectSearchScope, idFilter);
        StubIndex.getInstance().processAllKeys(CSharpIndexKeys.FIELD_INDEX, stringProcessor, projectSearchScope, idFilter);
    }

    @Override
    public void processElementsWithName(
        String name,
        Predicate<NavigationItem> navigationItemProcessor,
        FindSymbolParameters findSymbolParameters
    ) {
        Project project = findSymbolParameters.getProject();
        IdFilter idFilter = findSymbolParameters.getIdFilter();
        ProjectAwareSearchScope searchScope = findSymbolParameters.getSearchScope();

        Predicate genericProcessor = (Predicate) navigationItemProcessor;
        StubIndex.getInstance().processElements(
            CSharpIndexKeys.METHOD_INDEX,
            name,
            project,
            searchScope,
            idFilter,
            DotNetLikeMethodDeclaration.class,
            genericProcessor
        );
        StubIndex.getInstance().processElements(
            CSharpIndexKeys.EVENT_INDEX,
            name,
            project,
            searchScope,
            idFilter,
            DotNetEventDeclaration.class,
            genericProcessor
        );
        StubIndex.getInstance().processElements(
            CSharpIndexKeys.PROPERTY_INDEX,
            name,
            project,
            searchScope,
            idFilter,
            DotNetPropertyDeclaration.class,
            genericProcessor
        );
        StubIndex.getInstance().processElements(
            CSharpIndexKeys.FIELD_INDEX,
            name,
            project,
            searchScope,
            idFilter,
            DotNetFieldDeclaration.class,
            genericProcessor
        );
    }
}
