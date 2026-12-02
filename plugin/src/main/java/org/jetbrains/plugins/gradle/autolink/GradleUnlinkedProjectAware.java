// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.jetbrains.plugins.gradle.autolink;

import consulo.annotation.component.ExtensionImpl;
import consulo.disposer.Disposable;
import consulo.externalSystem.autolink.ExternalSystemProjectLinkListener;
import consulo.externalSystem.autolink.ExternalSystemUnlinkedProjectAware;
import consulo.externalSystem.model.ExternalSystemDataKeys;
import consulo.externalSystem.model.ProjectSystemId;
import consulo.externalSystem.service.project.ExternalSystemProjectRefresher;
import consulo.externalSystem.util.ExternalSystemApiUtil;
import consulo.gradle.GradleConstants;
import consulo.project.Project;
import consulo.util.lang.StringUtil;
import consulo.virtualFileSystem.VirtualFile;
import jakarta.annotation.Nonnull;
import org.jetbrains.plugins.gradle.settings.GradleProjectSettings;
import org.jetbrains.plugins.gradle.settings.GradleSettings;
import org.jetbrains.plugins.gradle.settings.GradleSettingsListener;
import org.jetbrains.plugins.gradle.util.GradleUtil;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

@ExtensionImpl
public class GradleUnlinkedProjectAware implements ExternalSystemUnlinkedProjectAware {
    private static final Set<String> KNOWN_GRADLE_FILES = Set.of(
        GradleConstants.DEFAULT_SCRIPT_NAME,
        GradleConstants.KOTLIN_DSL_SCRIPT_NAME,
        GradleConstants.SETTINGS_FILE_NAME,
        GradleConstants.KOTLIN_DSL_SETTINGS_FILE_NAME
    );

    @Nonnull
    @Override
    public ProjectSystemId getSystemId() {
        return GradleConstants.SYSTEM_ID;
    }

    @Nonnull
    @Override
    public String[] buildFileExtensions() {
        return GradleConstants.BUILD_FILE_EXTENSIONS;
    }

    @Override
    public boolean isBuildFile(@Nonnull Project project, @Nonnull VirtualFile buildFile) {
        return KNOWN_GRADLE_FILES.contains(buildFile.getName());
    }

    @Nonnull
    @Override
    public Set<String> getLinkedProjectsPaths(@Nonnull Project project) {
        Set<String> paths = new HashSet<>();
        for (GradleProjectSettings settings : GradleSettings.getInstance(project).getLinkedProjectsSettings()) {
            if (settings.getExternalProjectPath() != null) {
                paths.add(settings.getExternalProjectPath());
            }
        }
        return paths;
    }

    @Override
    public boolean isLinkedProject(@Nonnull Project project, @Nonnull String externalProjectPath) {
        return GradleSettings.getInstance(project).getLinkedProjectSettings(externalProjectPath) != null;
    }

    @Override
    public void subscribe(@Nonnull Project project, @Nonnull ExternalSystemProjectLinkListener listener, @Nonnull Disposable parentDisposable) {
        project.getMessageBus().connect(parentDisposable).subscribe(GradleSettingsListener.TOPIC, new GradleSettingsListener() {
            @Override
            public void onProjectsLinked(@Nonnull Collection<GradleProjectSettings> settings) {
                for (GradleProjectSettings projectSettings : settings) {
                    listener.onProjectLinked(projectSettings.getExternalProjectPath());
                }
            }

            @Override
            public void onProjectsUnlinked(@Nonnull Set<String> linkedProjectPaths) {
                for (String path : linkedProjectPaths) {
                    listener.onProjectUnlinked(path);
                }
            }
        });
    }

    @Nonnull
    @Override
    public CompletableFuture<?> linkAndLoadProjectAsync(@Nonnull Project project, @Nonnull String externalProjectPath) {
        project.putUserData(ExternalSystemDataKeys.NEWLY_IMPORTED_PROJECT, Boolean.TRUE);
        project.putUserData(ExternalSystemDataKeys.NEWLY_IMPORTED_SYSTEM_ID, GradleConstants.SYSTEM_ID);
        return ExternalSystemProjectRefresher.getInstance()
            .linkProject(project, GradleConstants.SYSTEM_ID, createLinkSettings(externalProjectPath));
    }

    /**
     * The settings a linked project starts out with: those the import of a Gradle project starts out with.
     */
    private static GradleProjectSettings createLinkSettings(String externalProjectPath) {
        GradleProjectSettings settings = new GradleProjectSettings();
        settings.setExternalProjectPath(ExternalSystemApiUtil.normalizePath(externalProjectPath));
        String gradleHome = GradleUtil.getLastUsedGradleHome();
        if (!StringUtil.isEmpty(gradleHome)) {
            settings.setGradleHome(gradleHome);
        }
        return settings;
    }

    @Nonnull
    @Override
    public CompletableFuture<?> unlinkProject(@Nonnull Project project, @Nonnull String externalProjectPath) {
        GradleSettings.getInstance(project).unlinkExternalProject(externalProjectPath);
        return CompletableFuture.completedFuture(null);
    }
}
