{{- define "ticket-drop.name" -}}
{{- .Release.Name | trunc 40 | trimSuffix "-" -}}
{{- end -}}

{{- define "ticket-drop.labels" -}}
app.kubernetes.io/instance: {{ .Release.Name }}
app.kubernetes.io/part-of: ticket-drop
app.kubernetes.io/managed-by: {{ .Release.Service }}
helm.sh/chart: {{ .Chart.Name }}-{{ .Chart.Version | replace "+" "_" }}
{{- end -}}

{{/* selector labels: include with (dict "root" $ "component" "app") */}}
{{- define "ticket-drop.selector" -}}
app.kubernetes.io/instance: {{ .root.Release.Name }}
app.kubernetes.io/name: {{ .component }}
{{- end -}}

{{- define "ticket-drop.image" -}}
{{ .root.Values.image.registry }}/ticket-drop-{{ .module }}:{{ .root.Values.image.tag | default .root.Chart.AppVersion }}
{{- end -}}

{{- define "ticket-drop.dbUrl" -}}
{{- if .Values.postgres.enabled -}}
jdbc:postgresql://{{ include "ticket-drop.name" . }}-postgres:5432/{{ .Values.postgres.database }}
{{- else -}}
{{ required "postgres.externalUrl is required when postgres.enabled=false" .Values.postgres.externalUrl }}
{{- end -}}
{{- end -}}

{{- define "ticket-drop.artemisUrl" -}}
{{- if .Values.artemis.enabled -}}
tcp://{{ include "ticket-drop.name" . }}-artemis:61616
{{- else -}}
{{ required "artemis.externalUrl is required when artemis.enabled=false" .Values.artemis.externalUrl }}
{{- end -}}
{{- end -}}

{{- define "ticket-drop.paymentUrl" -}}
{{- if .Values.paymentMock.enabled -}}
http://{{ include "ticket-drop.name" . }}-payment-mock:{{ .Values.paymentMock.service.port }}/payments
{{- else -}}
{{ required "externalPaymentProviderUrl is required when paymentMock.enabled=false" .Values.externalPaymentProviderUrl }}
{{- end -}}
{{- end -}}

{{- define "ticket-drop.venuesUri" -}}
{{- if .Values.sftp.enabled -}}
sftp://{{ include "ticket-drop.name" . }}-sftp:22/inbound?username={{ .Values.sftp.user }}&password=RAW({{ .Values.sftp.password }})&move=.done&moveFailed=.error&delay=5000&strictHostKeyChecking=no&useUserKnownHostsFile=false
{{- else -}}
{{ required "sftp.externalUri is required when sftp.enabled=false" .Values.sftp.externalUri }}
{{- end -}}
{{- end -}}
