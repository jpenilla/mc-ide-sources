// The classes are in an extra jar of the library, with its own sources jar, like test fixtures or a feature.
plugins { java; eclipse }

dependencies { implementation(installExtraJarModule()) { capabilities { requireCapability("lab:fake-extra") } } }
