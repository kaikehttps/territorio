-- Ajuste de enquadramento: a visão de chegada do programa de Polos Regionais passa a incluir
-- Limoeiro do Norte, Russas e Morada Nova por inteiro (antes, Morada Nova ficava cortada na borda).
-- Migração nova em vez de editar a V4, que já foi aplicada e tem checksum registrado.
update projeto
   set camera_latitude = -5.06, camera_longitude = -38.2, camera_zoom = 9.9
 where id = 'polos-regionais-ceara';
