{{- define "hotel-management.name" -}}
{{- default .Chart.Name .Values.nameOverride | trunc 63 | trimSuffix "-" -}}
{{- end -}}

{{- define "hotel-management.fullname" -}}
{{- printf "%s-%s" .Release.Name (include "hotel-management.name" .) | trunc 63 | trimSuffix "-" -}}
{{- end -}}

{{- define "hotel-management.labels" -}}
app.kubernetes.io/name: {{ include "hotel-management.name" . }}
app.kubernetes.io/instance: {{ .Release.Name }}
app.kubernetes.io/version: {{ .Chart.AppVersion | quote }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
helm.sh/chart: {{ printf "%s-%s" .Chart.Name .Chart.Version | replace "+" "_" }}
{{- end -}}

{{- define "hotel-management.selectorLabels" -}}
app.kubernetes.io/name: {{ include "hotel-management.name" . }}
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end -}}
