# Workflow Engine

El motor de flujos es un proyecto aparte, en [workflow-engine](workflow-engine). Esa carpeta se puede copiar y correr sola: guarda la configuracion de cada producto en MongoDB y el borrador de cada cliente en Redis.

Lo que no es el motor vive en [demo](demo): Docker Compose, el script de arranque y el MFE de prueba. El MFE no forma parte del motor. Sirve para recorrer un flujo con form-js.

## Demo

```powershell
.\demo\scripts\dev-up.ps1
```

En otra terminal, el motor:

```powershell
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\jdk-21.0.13.1+2"
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
cd workflow-engine
.\mvnw.cmd spring-boot:run
```

Y la pantalla:

```powershell
cd demo/mfe
npm install
npm run dev
```

Al arrancar, el motor carga `workflow-engine/src/main/resources/flows/*.json` en MongoDB. El demo trae `sale` (5 steps), `claim` (3 steps) e `insurance` (5 steps: product info, coverages, user inputs, payment method, confirmation).

La API queda en `http://localhost:8080` y el MFE en `http://localhost:5173`.
