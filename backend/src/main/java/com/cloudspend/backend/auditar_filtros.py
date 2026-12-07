import re
import sys
from pathlib import Path

RAIZ = Path(sys.argv[1]) if len(sys.argv) > 1 else Path('backend/src/main/java/com/cloudspend/backend')
PERMITIDOS_FINDALL = {'servicioRepository'}                 # catálogo global de servicios
REPOS_SIN_USUARIO = {'ServicioCloudRepository', 'UsuarioRepository'}
TABLAS = re.compile(r'\b(gastos_cloud|metricas_utilizacion|presupuestos|alertas|recomendaciones|recursos_cloud|GastoCloud|MetricaUtilizacion|Presupuesto|Alerta|Recomendacion|RecursoCloud)\b')

problemas, revisados = [], 0

def linea_de(texto, pos):
    return texto.count('\n', 0, pos) + 1

for ruta in sorted(RAIZ.rglob('*.java')):
    texto = ruta.read_text(encoding='utf-8')
    rel = ruta.relative_to(RAIZ)
    capa = rel.parts[0]
    revisados += 1

    if capa in ('service', 'controller'):
        # 1) findAll() sobre cualquier repositorio que no sea el catálogo
        for m in re.finditer(r'(\w+)\.findAll\(\)', texto):
            if m.group(1) not in PERMITIDOS_FINDALL:
                problemas.append(f'{rel}:{linea_de(texto, m.start())}  {m.group(0)} devuelve datos de TODOS los usuarios')
        # 2) escrituras directas con save/delete (solo se permiten recursos y usuarios al registrarlos)
        for m in re.finditer(r'(\w+)\.(save|saveAll|delete\w*)\(', texto):
            if m.group(1) not in ('recursoRepository', 'usuarioRepository'):
                problemas.append(f'{rel}:{linea_de(texto, m.start())}  {m.group(0)} escribe sin pasar por una consulta con usuario')
        # 3) consultas con EntityManager: la sentencia completa debe mencionar al usuario
        for m in re.finditer(r'em\.create(Native)?Query\(', texto):
            fin = texto.index(';', m.start())
            sentencia = texto[m.start():fin]
            ok = re.search(r'usuario|:u\b|RECURSOS_DEL_USUARIO', sentencia)
            if not ok and 'filtro.condiciones()' in sentencia and '.obligatorio(' in texto:
                ok = True
            if not ok:
                problemas.append(f'{rel}:{linea_de(texto, m.start())}  consulta con EntityManager sin filtro de usuario')

    if capa == 'repository' and ruta.stem not in REPOS_SIN_USUARIO:
        # 4) métodos derivados (find/count/exists) deben nombrar al usuario
        for m in re.finditer(r'\b((?:find|count|exists|delete)\w*)\(', texto):
            nombre = m.group(1)
            if nombre in ('findAll', 'findById', 'existsById'):
                continue
            if 'Usuario' not in nombre and 'ultimaFecha' not in nombre:
                problemas.append(f'{rel}:{linea_de(texto, m.start())}  método {nombre}() no incluye el usuario')
        # 5) consultas @Query: JPQL o SQL que toquen tablas de datos deben filtrar por usuario (directo o vía recurso)
        for m in re.finditer(r'@Query\((?:value\s*=\s*)?("""|")(.*?)\1', texto, re.S):
            cuerpo = m.group(2)
            if TABLAS.search(cuerpo) and not re.search(r'usuario', cuerpo, re.I):
                problemas.append(f'{rel}:{linea_de(texto, m.start())}  @Query sobre datos sin filtro de usuario')

print(f'Archivos revisados: {revisados}')
if problemas:
    print(f'\nSE ENCONTRARON {len(problemas)} PROBLEMAS:')
    for p in problemas:
        print('  -', p)
    sys.exit(1)
print('Sin problemas: todo acceso a datos revisado está limitado al usuario con sesión.')