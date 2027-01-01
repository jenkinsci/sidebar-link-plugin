[![Build Status](https://ci.jenkins.io/job/Plugins/job/sidebar-link-plugin/job/master/badge/icon)](https://ci.jenkins.io/job/Plugins/job/sidebar-link-plugin/job/master/)
[![Build Appveyor](https://ci.appveyor.com/api/projects/status/td957y8vrmb76ggt?svg=true)](https://ci.appveyor.com/project/damianszczepanik/sidebar-link-plugin)

# Sidebar Link Plug-in for Jenkins

Add links in the sidebar of the Jenkins main page, view tabs and project pages.

This simple plugin adds an Additional Sidebar Links section in the main Jenkins configuration page, with settings for link URLs, texts and icons. These links will be shown in the top-level Jenkins pages (main page, user list, build history, My Projects and other project view tabs). Sidebar links for particular jobs may also be added in the job configuration pages.

## Usage

### Global Links

#### UI
```
Manage Jenkins -> System -> Additional Sidebar Links
```

#### JCasC
```yaml
unclassified:
  sidebarGlobalLink:
    links:
    - displayName: "EXAMPLE"
      iconFileName: "symbol-link"
      urlName: "https://example.com"
```

**NOTE:** In some versions of Jenkins, these links will only appear in the "More actions" drop-down header menu, not the sidebar.

### Node Links

#### UI
```
Nodes -> <NODE_NAME> -> Configure -> Sidebar Links
```

#### JCasC
```yaml
jenkins:
  nodes:
    - permanent:
        name: example-node-name
        nodeProperties:
          - nodeLinks:
              links:
              - displayName: "EXAMPLE"
                iconFileName: "symbol-link"
                urlName: "https://example.com"
```
### Folder Links

#### UI
```
<JOB> -> Configure -> Sidebar Links
```

#### JCasC
**NOTE: ** Requires [Job DSL Plugin](https://plugins.jenkins.io/job-dsl/)
```yaml
jobs:
  - script: |
      folder('Example Folde') {
        properties {
          sidebarLinks {
            displayName('Example')
            urlName('https://example.com')
            iconFileName('symbol-link')
          }
        }
      }
```

### Job Links

#### UI 
```
<JOB> -> Configure -> Sidebar Links
```

#### JCasC
```yaml
items:
  items:
    - freestyle:
        name: "example-job"
        properties:
          - sidebarLinks:
              links:
              - displayName: "EXAMPLE"
                iconFileName: "symbol-link"
                urlName: "https://example.com"
```

#### Pipeline
```groovy
properties([
  sidebarLinks(
    [displayName: 'Example', urlName: 'https://example.com', iconFileName: 'symbol-link']
  )
])
```

### Icons

If the icon name is prefixed with "symbol-", a [Jenkins Symbol](https://www.jenkins.io/doc/developer/views/symbols/) will be used.

If just a file name (like "abc.gif") is provided, it will be interpreted as a file name inside JENKINS_HOME/images/24x24. This is useful for using one of the stock images.

If an absolute file name that starts from '/' is provided (like "/plugin/foo/abc.gif"), then it will be interpreted as a path from the context root of Jenkins. This is useful to pick up image files from a plugin.

Finally, if not provided (`null` or blank), a the default help icon will be used.

### Link Protection

All absolute URLs provided to any usage of this plugin must have one of the following schemas:
- `http`, `https`, `ftp`, `ftps`, `mailto`, `news`, `irc`, `gopher`, `nntp`, `feed`, `telnet`, `mms`, `rtsp`, `svn`, `tel`, `fax`, `xmpp`

This list can be overridden through a JVM system property:
```sh
java -Dhudson.plugins.sidebar_link.LinkProtection.whitelistedSchemes=https,mailto -jar jenkins.war
```

Relative links do not have such a requirement.

## Change log

See [CHANGELOG.md](CHANGELOG.md).
