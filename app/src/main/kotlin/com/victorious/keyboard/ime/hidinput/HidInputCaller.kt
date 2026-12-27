/*
 * Copyright (C) 2026 Victorious Keyboard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.victorious.keyboard.ime.hidinput

import com.victorious.keyboard.ime.fleettheme.FleetThemeAccess

/**
 * VictorLaunch is the only allowed caller. The certificate pin is the fleet-theme pin
 * ([FleetThemeAccess.certificatePinned]); this check does not keep a second copy of that constant.
 * A matching package with any other certificate is refused. A matching certificate on any other
 * package is refused. Every package on the calling UID must pass.
 */
object HidInputCaller {
    fun authorized(packages: List<String>, certsFor: (String) -> List<String>): Boolean {
        if (packages.isEmpty()) return false
        return packages.all { packageName ->
            packageName in HidInputProtocol.allowedPackages &&
                FleetThemeAccess.certificatePinned(certsFor(packageName))
        }
    }
}
