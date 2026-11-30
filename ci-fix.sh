#!/usr/bin/env bash
set -euo pipefail
p=project/src/main/java/com/denis/newdawn
sed -i 's/rebuildWidgets()/rebuildEditorWidgets()/g' "$p/client/PortalCommandEditorScreen.java" "$p/client/FadeConfigScreen.java"
sed -i 's/getDefaultDimensions(Pose pose)/getDimensions(Pose pose)/' "$p/entity/PortalEntity.java"
