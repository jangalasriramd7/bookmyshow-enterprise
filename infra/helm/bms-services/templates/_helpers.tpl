{{- define "bms.name" -}}
{{- .Chart.Name -}}
{{- end -}}
{{- define "bms.labels" -}}
app.kubernetes.io/part-of: bookmyshow
app.kubernetes.io/managed-by: Helm
helm.sh/chart: {{ .Chart.Name }}-{{ .Chart.Version | replace "+" "_" }}
{{- end -}}
