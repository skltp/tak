TAK data export
===============

These scripts export TAK data to a file and upload it to an SFTP server.

Kubernetes deployment
---------------------
The reference Helm chart can run the export as an optional CronJob. Set
exportCronJob.schedule to enable it and configure the required database and SFTP
environment variables. The CronJob expects a Kubernetes Secret named
cooperation-keys, mounted at /home/groovy/.ssh; set TAK_EXPORT_SFTP_KEYFILE to the
key's path in that directory. See ../../doc/helm_values.md for chart settings.

Standalone scheduling
---------------------
The scripts can also be run by an environment-managed scheduler where the Groovy
runtime, required environment variables, and SFTP key are configured. The following
files are involved:

    tak-export-env-setup.sh
    tak-export.sh
    TakExport.groovy

Configure the required TAK_EXPORT_* variables in the execution environment before
scheduling tak-export.sh. Do not put credentials or private keys in source control.
