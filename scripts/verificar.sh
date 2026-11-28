#!/usr/bin/env bash
set -euo pipefail
root=$(git rev-parse --show-toplevel)
out="$root/.evidencias"
mkdir -p "$out"
base=$(mktemp -d)
rmdir "$base"
git worktree add --detach "$base" 8d79d97db0314b6a66b4b248e4849650dd64bc09
trap 'git worktree remove --force "$base"' EXIT
medir() (
  cd "$1"
  fase="$2"
  mkdir -p "$out/$fase"
  mvn -B clean test 2>&1 | tee "$out/$fase/maven.log"
  cp -a target/site/jacoco "$out/$fase/jacoco"
  cp -a target/surefire-reports "$out/$fase/surefire"
  for alcance in CalculadoraPrecio reportes global; do
    if [[ "$alcance" == CalculadoraPrecio ]]; then
      args=(-Dpit.clases=pe.edu.ulima.is2.viajes.servicio.CalculadoraPrecio)
    elif [[ "$alcance" == reportes ]]; then
      args=(-Dpit.clases=pe.edu.ulima.is2.viajes.reportes.*)
    else
      [[ "$fase" == final ]] || continue
      args=()
    fi
    rm -rf target/pit-reports
    mvn -B test-compile org.pitest:pitest-maven:mutationCoverage "${args[@]}" 2>&1 | tee "$out/$fase/pit-$alcance.log"
    cp -a target/pit-reports "$out/$fase/pit-$alcance"
  done
)
medir "$base" inicial
medir "$root" final
# Capturas reales de los HTML generados, si el navegador está instalado.
if command -v google-chrome >/dev/null; then
  for fase in inicial final; do
    for ruta in jacoco/pe.edu.ulima.is2.viajes.servicio/PoliticaCancelacion.html jacoco/pe.edu.ulima.is2.viajes.servicio/CalculadoraPrecio.html pit-CalculadoraPrecio/index.html pit-reportes/index.html pit-global/pe.edu.ulima.is2.viajes.servicio/index.html; do
      archivo="$out/$fase/$ruta"
      [[ -f "$archivo" ]] || continue
      nombre=${ruta//\//_}
      google-chrome --headless --no-sandbox --disable-gpu --window-size=1500,900 --screenshot="$out/$fase/${nombre%.html}.png" "file://$archivo" || true
    done
  done
fi
