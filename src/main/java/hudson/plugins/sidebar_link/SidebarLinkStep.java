/*
 * The MIT License
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package hudson.plugins.sidebar_link;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.AbortException;
import hudson.EnvVars;
import hudson.Extension;
import hudson.Util;
import hudson.model.AbstractProject;
import hudson.model.Run;
import hudson.model.TaskListener;
import hudson.tasks.BuildStepDescriptor;
import hudson.tasks.Builder;
import hudson.util.FormValidation;
import java.io.IOException;
import jenkins.model.Jenkins;
import jenkins.tasks.SimpleBuildStep;
import org.jenkinsci.Symbol;
import org.kohsuke.stapler.DataBoundConstructor;
import org.kohsuke.stapler.DataBoundSetter;
import org.kohsuke.stapler.QueryParameter;

/**
 * Build step that adds a {@link LinkAction} to a single build's sidebar.
 */
public class SidebarLinkStep extends Builder implements SimpleBuildStep {

    private final String urlName;
    private final String displayName;
    private String iconFileName = "";

    @DataBoundConstructor
    public SidebarLinkStep(@NonNull String urlName, @NonNull String displayName) {
        this.urlName = Util.fixNull(urlName);
        this.displayName = Util.fixNull(displayName);
    }

    @NonNull
    public String getUrlName() {
        return urlName;
    }

    @NonNull
    public String getDisplayName() {
        return displayName;
    }

    @NonNull
    public String getIconFileName() {
        return iconFileName;
    }

    @DataBoundSetter
    public void setIconFileName(@CheckForNull String iconFileName) {
        this.iconFileName = Util.fixNull(iconFileName);
    }

    @Override
    public boolean requiresWorkspace() {
        return false;
    }

    @Override
    public void perform(@NonNull Run<?, ?> run, @NonNull EnvVars env, @NonNull TaskListener listener)
            throws IOException {
        String resolvedUrl = env.expand(urlName);
        String resolvedDisplayName = env.expand(displayName);
        String resolvedIconFileName = env.expand(iconFileName);
        if (resolvedUrl == null || resolvedUrl.isBlank()) {
            throw new AbortException("Sidebar link URL must not be blank");
        }
        if (resolvedDisplayName == null || resolvedDisplayName.isBlank()) {
            throw new AbortException("Sidebar link display name must not be blank");
        }
        LinkAction action;
        try {
            action = new LinkAction(resolvedUrl, resolvedDisplayName, resolvedIconFileName);
        } catch (IllegalArgumentException e) {
            throw new AbortException(e.getMessage());
        }
        if (!run.getActions(LinkAction.class).contains(action)) {
            run.addAction(action);
            run.save();
        }
    }

    @Extension
    @Symbol("sidebarLink")
    public static final class DescriptorImpl extends BuildStepDescriptor<Builder> {

        @NonNull
        @Override
        public String getDisplayName() {
            return "Add Sidebar Link";
        }

        @Override
        public boolean isApplicable(Class<? extends AbstractProject> jobType) {
            return true;
        }

        public FormValidation doCheckUrlName(@QueryParameter String value) {
            if (value == null || value.isBlank()) {
                return FormValidation.error("The provided URL is blank or empty");
            }
            String sanitized = value.replaceAll("\\$\\{[^}]+}|\\$[A-Za-z_][A-Za-z0-9_]*", "placeholder");
            return LinkProtection.verifyUrl(sanitized);
        }

        public FormValidation doCheckDisplayName(@QueryParameter String value) {
            return Jenkins.get().getDescriptorByType(SidebarLinkPlugin.class).doCheckLinkText(value);
        }

        public FormValidation doCheckIconFileName(@QueryParameter String value) {
            return Jenkins.get().getDescriptorByType(SidebarLinkPlugin.class).doCheckLinkIcon(value);
        }
    }
}
