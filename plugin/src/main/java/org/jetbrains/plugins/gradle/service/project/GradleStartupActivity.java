/*
 * Copyright 2000-2013 JetBrains s.r.o.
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
package org.jetbrains.plugins.gradle.service.project;

import consulo.annotation.component.ExtensionImpl;
import consulo.project.Project;
import consulo.project.startup.PostStartupActivity;
import consulo.ui.UIAccess;
import jakarta.annotation.Nonnull;
import org.jetbrains.plugins.gradle.service.GradleBuildClasspathManager;

/**
 * An unlinked Gradle project is found by the platform, through {@link org.jetbrains.plugins.gradle.autolink.GradleUnlinkedProjectAware}.
 *
 * @author Vladislav.Soroka
 * @since 2013-12-10
 */
@ExtensionImpl
public class GradleStartupActivity implements PostStartupActivity {
    @Override
    public void runActivity(@Nonnull Project project, @Nonnull UIAccess uiAccess) {
        configureBuildClasspath(project);
    }

    private static void configureBuildClasspath(@Nonnull final Project project) {
        GradleBuildClasspathManager.getInstance(project).reload();
    }
}
