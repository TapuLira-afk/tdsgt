#!/usr/bin/env bash
# Prueba end-to-end del stack tdsgt desplegado con docker compose.
# Uso: ./scripts/smoke-test.sh [BASE_URL]   (por defecto http://127.0.0.1:8088)
set -uo pipefail

BASE="${1:-http://127.0.0.1:8088}"
PASS=0
FAIL=0

ok()   { PASS=$((PASS + 1)); printf '  \033[32mPASS\033[0m %s\n' "$1"; }
ko()   { FAIL=$((FAIL + 1)); printf '  \033[31mFAIL\033[0m %s\n' "$1"; }
check(){ if [ "$2" = "$3" ]; then ok "$1 ($2)"; else ko "$1 (esperado '$3', obtenido '$2')"; fi; }

echo "== 1. Disponibilidad de servicios"
for path in / /api/tickets /api/decisions /api/decisions/stats; do
  code=$(curl -s -o /dev/null -w '%{http_code}' "$BASE$path")
  check "GET $path" "$code" "200"
done
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$BASE/graphql" \
  -H 'Content-Type: application/json' -d '{"query":"{ __typename }"}')
check "POST /graphql" "$code" "200"

echo "== 2. Validación de entrada (400 con detalle)"
body=$(curl -s -X POST "$BASE/api/tickets" -H 'Content-Type: application/json' \
  -d '{"titulo":"","descripcion":"corta","urgencia":9}')
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$BASE/api/tickets" \
  -H 'Content-Type: application/json' -d '{"titulo":"","descripcion":"corta","urgencia":9}')
check "POST /api/tickets inválido" "$code" "400"
echo "$body" | grep -q '"details"' && ok "respuesta incluye details por campo" || ko "respuesta sin details"

echo "== 3. Alta de tickets"
declare -a IDS=()
crear() {
  local resp; resp=$(curl -s -X POST "$BASE/api/tickets" -H 'Content-Type: application/json' -d "$1")
  local id; id=$(echo "$resp" | sed -n 's/.*"id":\([0-9]*\).*/\1/p')
  IDS+=("$id")
  echo "  creado ticket $id"
}
crear '{"titulo":"No puedo conectar a la VPN","descripcion":"Desde ayer no consigo conectar a la VPN corporativa, me da error 619 al autenticar.","urgencia":3}'
crear '{"titulo":"Solicitud de cotización para 40 licencias","descripcion":"Necesitamos presupuesto para renovar 40 licencias del producto y saber condiciones de pago.","urgencia":2}'
crear '{"titulo":"Cobro duplicado en la factura de octubre","descripcion":"Me han cobrado dos veces la factura de octubre, necesito el reembolso del duplicado.","urgencia":4}'

echo "== 4. Clasificación asíncrona (Kafka + Laya + outbox)"
for intento in $(seq 1 30); do
  estados=$(curl -s "$BASE/api/tickets")
  listos=$(echo "$estados" | grep -o '"estado":"PROCESADO"' | wc -l)
  [ "$listos" -ge 3 ] && break
  sleep 2
done
check "tickets PROCESADO" "$listos" "3"

for id in "${IDS[@]}"; do
  t=$(curl -s "$BASE/api/tickets/$id")
  cat=$(echo "$t" | sed -n 's/.*"categoria":"\([A-Z_]*\)".*/\1/p')
  case "$cat" in
    SOPORTE|VENTAS|FACTURACION|INFORMATICA) ok "ticket $id clasificado como $cat" ;;
    *) ko "ticket $id sin categoría válida ('$cat')" ;;
  esac
done

echo "== 5. Historial y decisiones"
h=$(curl -s "$BASE/api/tickets/${IDS[0]}/historial")
echo "$h" | grep -q '"origen":"CREACION"' && ok "historial: alta registrada" || ko "historial sin alta"
echo "$h" | grep -q '"origen":"DECISION"' && ok "historial: clasificación registrada" || ko "historial sin clasificación"

stats=$(curl -s "$BASE/api/decisions/stats")
echo "$stats" | grep -q '"porCategoria"' && ok "stats con forma porCategoria" || ko "stats con forma inesperada"
total=$(echo "$stats" | sed -n 's/.*"total":\([0-9]*\).*/\1/p')
check "decisiones registradas" "$total" "3"

gql=$(curl -s -X POST "$BASE/graphql" -H 'Content-Type: application/json' \
  -d '{"query":"{ decisiones(limit:3){ ticketId categoria probabilidad } }"}')
echo "$gql" | grep -q '"categoria":"SOPORTE"' && ok "GraphQL devuelve decisiones" || ko "GraphQL sin decisiones"

echo "== 6. Actualización y borrado lógico"
code=$(curl -s -o /dev/null -w '%{http_code}' -X PUT "$BASE/api/tickets/${IDS[0]}" \
  -H 'Content-Type: application/json' -d '{"titulo":"VPN corporativa (actualizado)","descripcion":"Sigue el error 619, revisado por el equipo de redes.","urgencia":4}')
check "PUT /api/tickets/{id}" "$code" "200"
code=$(curl -s -o /dev/null -w '%{http_code}' -X DELETE "$BASE/api/tickets/${IDS[0]}?usuario=smoke")
check "DELETE /api/tickets/{id}" "$code" "204"
code=$(curl -s -o /dev/null -w '%{http_code}' "$BASE/api/tickets/${IDS[0]}")
check "GET ticket eliminado" "$code" "404"

echo
echo "RESULTADO: $PASS correctos, $FAIL fallidos"
[ "$FAIL" -eq 0 ] || exit 1
