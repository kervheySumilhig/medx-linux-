MedX - Medical Supply Expiration Tracker (Linux App Package)
============================================================

OPTION 1: BUILD AUTOMATICALLY IN THE CLOUD (NO LINUX PC NEEDED)
---------------------------------------------------------------
1. Create a new repository on GitHub (https://github.com/new).
2. Extract this ZIP and upload all files (including the .github folder) to the
   root of your repository.
3. Open the "Actions" tab in your GitHub repository.
4. Click the "Build MedX Linux App" workflow run (starts automatically on push,
   or click "Run workflow").
5. When it finishes (~2 minutes), download the "MedX-Linux" artifact. It gives
   you THREE ready-to-run Linux deliverables:
   - medx_1.0.0-1_amd64.deb      -> Native Ubuntu/Debian/Mint installer
                                    (install via: sudo apt install ./medx_1.0.0-1_amd64.deb)
   - MedX-Linux-Portable.tar.gz  -> Standalone Linux app (works on ANY distro,
                                    no Java needed; extract and run ./MedX/bin/MedX)
   - MedX.jar                    -> Tiny executable JAR (run via: java -jar MedX.jar)

OPTION 2: BUILD OR RUN LOCALLY ON LINUX (OR TERMUX + XFCE)
----------------------------------------------------------
- Run immediately:
    chmod +x run-linux.sh
    ./run-linux.sh

- Build the standalone .deb installer & portable Linux bundle locally:
    chmod +x build-linux.sh
    ./build-linux.sh

- Add MedX to your local Linux Applications menu:
    chmod +x install-desktop-entry.sh
    ./install-desktop-entry.sh

DEMO LOGIN CREDENTIALS
----------------------
- drsantos / medx123
- nurselee / medx123
- admin    / admin123
