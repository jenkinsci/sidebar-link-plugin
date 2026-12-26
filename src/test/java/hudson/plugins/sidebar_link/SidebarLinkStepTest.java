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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.Result;
import hudson.util.FormValidation;
import org.htmlunit.ElementNotFoundException;
import org.htmlunit.html.HtmlAnchor;
import org.htmlunit.html.HtmlPage;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.Issue;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class SidebarLinkStepTest {

    @Issue({"#73", "JENKINS-8600"})
    @Test
    void pipelineStepAddsSidebarLinkOnlyToBuildPageAndExpandsEnvVars(JenkinsRule rule) throws Exception {
        WorkflowJob job = rule.jenkins.createProject(WorkflowJob.class, "build-link-pipeline");
        job.setDefinition(new CpsFlowDefinition("""
                pipeline {
                    agent none
                    stages {
                        stage('Example') {
                            steps {
                                sidebarLink(
                                    urlName: 'https://example.com/builds/${BUILD_NUMBER}',
                                    displayName: 'Build ${BUILD_NUMBER} Report',
                                    iconFileName: 'symbol-link'
                                )
                            }
                        }
                    }
                }""", true));

        WorkflowRun build = rule.buildAndAssertSuccess(job);

        LinkAction action = build.getAction(LinkAction.class);
        assertNotNull(action);
        assertEquals("https://example.com/builds/1", action.getUrlName());
        assertEquals("Build 1 Report", action.getDisplayName());
        assertEquals("symbol-link", action.getIconFileName());
        assertNull(job.getAction(LinkAction.class));

        JenkinsRule.WebClient wc = rule.createWebClient();
        HtmlPage buildPage = wc.getPage(build);
        HtmlAnchor buildLink = buildPage.getAnchorByText("Build 1 Report");
        assertEquals("https://example.com/builds/1", buildLink.getHrefAttribute());

        HtmlPage jobPage = wc.getPage(job);
        org.junit.jupiter.api.Assertions.assertThrows(
                ElementNotFoundException.class, () -> jobPage.getAnchorByText("Build 1 Report"));
    }

    @Test
    void freestyleStepConfigRoundTripAndExecution(JenkinsRule rule) throws Exception {
        FreeStyleProject project = rule.createFreeStyleProject("build-link-freestyle");
        SidebarLinkStep step = new SidebarLinkStep("https://example.com/${JOB_NAME}/${BUILD_NUMBER}", "Artifact");
        step.setIconFileName("");
        project.getBuildersList().add(step);

        FreeStyleProject reloaded = rule.configRoundtrip(project);
        SidebarLinkStep configured = reloaded.getBuildersList().get(SidebarLinkStep.class);
        assertNotNull(configured);
        rule.assertEqualDataBoundBeans(step, configured);

        FreeStyleBuild build = rule.buildAndAssertSuccess(reloaded);
        HtmlAnchor buildLink = rule.createWebClient().getPage(build).getAnchorByText("Artifact");
        assertEquals("https://example.com/build-link-freestyle/1", buildLink.getHrefAttribute());
    }

    @Test
    void unsafeUrlFailsBuildAndValidation(JenkinsRule rule) throws Exception {
        SidebarLinkStep.DescriptorImpl descriptor = rule.jenkins.getDescriptorByType(SidebarLinkStep.DescriptorImpl.class);
        assertEquals(FormValidation.Kind.ERROR, descriptor.doCheckUrlName("javascript:alert(1)").kind);
        assertEquals(FormValidation.Kind.ERROR, descriptor.doCheckUrlName("javascript:alert('${BUILD_NUMBER}')").kind);
        assertEquals(FormValidation.Kind.OK, descriptor.doCheckUrlName("https://example.com/${BUILD_NUMBER}").kind);

        FreeStyleProject project = rule.createFreeStyleProject("build-link-unsafe");
        project.getBuildersList().add(new SidebarLinkStep("javascript:alert(1)", "Unsafe"));
        rule.assertBuildStatus(Result.FAILURE, project.scheduleBuild2(0).get());
    }
}
