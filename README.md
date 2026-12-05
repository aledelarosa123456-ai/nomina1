# Titanium Nómina Lite 1.0

Aplicación Android independiente, basada en el proyecto previo Nómina Cuba v4 y simplificada para **una entidad y un único trabajador**.

## Funciones incluidas
- Datos de una entidad: nombre, NIT y dirección.
- Registro de un solo trabajador: nombre, CI y tarifa mensual.
- Nómina por período con límite de 24 días.
- Acumulación de vacaciones al 9,09 % y submayor de días e importe.
- Registro del disfrute de vacaciones.
- Cálculo de CESS e IIP progresivos con las escalas codificadas en el proyecto base.
- Aportes empresariales: Seguridad Social 12,5 % y Fuerza de Trabajo 5 % sobre la base configurada.
- Resumen ONAT con selección de conceptos y descuento del 3 % si se elige Transfermóvil.
- Reportes e historial por período.
- Respaldo JSON compartible.
- Datos guardados localmente; los cálculos no requieren conexión.

## Crear el APK gratis desde Android o PC
1. Descomprime este ZIP.
2. Crea un repositorio en GitHub y sube el contenido de la carpeta `v4` (no la carpeta contenedora).
3. Abre **Actions** en el repositorio y ejecuta el flujo **Build APK** (también se ejecuta al subir cambios a `main`).
4. Cuando termine, abre la ejecución y descarga el artefacto `NominaCuba-debug-apk`.
5. Extrae el ZIP descargado e instala `app-debug.apk` en Android. Puede ser necesario autorizar la instalación desde esa fuente.

El flujo usa Java 17 y Gradle 8.10 en GitHub Actions. No requiere Android Studio en el teléfono.

## Límites y validación
Esta entrega es el **proyecto fuente**, no un APK ya compilado. En este entorno no está disponible Gradle/Android SDK para compilar y probar el binario. Antes de usarla en una nómina real, contrasta los resultados con el Excel que validaste y verifica las normas cubanas vigentes. Las tasas y escalas son parámetros heredados del proyecto anterior; no constituyen una certificación legal.
