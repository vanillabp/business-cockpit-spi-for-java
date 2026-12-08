![](./readme/vanillabp-headline.png)

# VanillaBP Business Cockpit - SPI for Java

[![Apache License V.2](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](./LICENSE)

The annotations and interfaces a workflow module's business code is written with to say what its
user tasks and its business cases are about. It is an extension of
[VanillaBP's own SPI](https://github.com/vanillabp/spi-for-java) for the
[VanillaBP Business Cockpit](https://github.com/vanillabp/business-cockpit), and it is published as
`io.vanillabp.businesscockpit:spi-for-java`.

**This file is for somebody working on this repository.** How the SPI is used is in the
[wiki of this repository](https://github.com/vanillabp/business-cockpit-spi-for-java/wiki). How the
cockpit is run and how a workflow module is connected to it is in the
[wiki of the Business Cockpit](https://github.com/vanillabp/business-cockpit/wiki).

**Contents:**

1. [Documentation](#documentation)
2. [What is here](#what-is-here)
3. [What a change to it costs](#what-a-change-to-it-costs)
4. [Building it](#building-it)
5. [Releasing it](#releasing-it)
6. [Noteworthy & Contributors](#noteworthy--contributors)
7. [License](#license)

## Documentation

The [wiki](https://github.com/vanillabp/business-cockpit-spi-for-java/wiki/) has one page per topic:

1. [Reporting workflows and user tasks](https://github.com/vanillabp/business-cockpit-spi-for-java/wiki/Reporting-workflows-and-user-tasks): `@UserTaskDetailsProvider`, `@WorkflowDetailsProvider`, the details they return, the initiator, and `BusinessCockpitService`.
2. [Who may see a workflow module](https://github.com/vanillabp/business-cockpit-spi-for-java/wiki/Who-may-see-a-workflow-module): `WorkflowModuleDetailsProvider` and `WorkflowModuleGroupHierarchy`.

The [Templates](https://github.com/vanillabp/business-cockpit/wiki/Templates) page of the cockpit's
wiki says how a template fills the title of a task or a case where your code does not.

## What is here

Everything lives below `io.vanillabp.spi.cockpit`. The module depends on nothing but VanillaBP's
own SPI, so a workflow module can compile against it without inheriting anything else. A workflow
module usually gets it through the module `support` of the Business Cockpit, which depends on it.

|      Package      |                                                                                               What it holds                                                                                                |
|-------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `usertask`        | `@UserTaskDetailsProvider` and its repeatable container, the details a method returns, the prefilled details it is handed, and the notification settings                                                   |
| `workflow`        | `@WorkflowDetailsProvider` and the same pair of details interfaces for a business case                                                                                                                     |
| `details`         | `@DetailsEvent`, the parameter saying which lifecycle event caused the call                                                                                                                                |
| `workflowmodules` | `WorkflowModuleDetailsProvider`, the bean saying which groups may see a workflow module, and `WorkflowModuleGroupHierarchy` with its event, for a group hierarchy which changes while the application runs |
| (root)            | `BusinessCockpitService`, which a workflow service injects to report a change of its own, and `Initiator`                                                                                                  |

Both details provider annotations carry a `version` attribute, and it picks the method by the
deployed version of the BPMN process. It is written the way `@WorkflowTask` writes it, version tags
included, and it goes through the same selection of VanillaBP. Version 1 documented the attribute on
`@UserTaskDetailsProvider` and never read it; version 2 reads it and gives `@WorkflowDetailsProvider`
the same one.

The module depends on `io.vanillabp:spi-for-java` 1.1.0, a release on purpose: nothing it needs is
newer. An application gets the version of the VanillaBP BOM it imports instead.

## What a change to it costs

This module is compiled against by every application using the cockpit. In
[business-cockpit](https://github.com/vanillabp/business-cockpit) it is read by `support`, by the
cockpit itself and by `extensions-commons`, and through `extensions-commons` by the BPMS extensions
in their own repositories. It must never depend on `support`, because `support` depends on it. An
addition is cheap, a rename is not, and a change to what a details provider may declare as a
parameter has to be followed in `BusinessCockpitHandlers` of `extensions-commons`.

The Maven coordinates are the ones the module had while it lived in `spi-for-java/` of
business-cockpit, up to Business Cockpit 1.0. Its history came along.

## Building it

Java 21 or newer and Maven 3.9. The Central Portal refuses a release bundle staged with Maven 3.10,
so the workflows bring their own 3.9.

```sh
mvn install
```

The build checks the formatting with Spotless and fails on a javadoc warning. `mvn spotless:apply`
formats everything before a commit.

## Releasing it

The workflow "Release 🚀" releases it, with the input `train` for a release train of
[maven-release-parent](https://github.com/vanillabp/maven-release-parent). In a train it comes after
`adapter-platform-integration` and before `business-cockpit`, which reads it.

## Noteworthy & Contributors

VanillaBP was developed by [Phactum](https://www.phactum.at) with the intention of giving back to the community as it has benefited the community in the past.

![Phactum](./readme/phactum.png)

## License

Copyright 2026 Phactum Softwareentwicklung GmbH

Licensed under the Apache License, Version 2.0
