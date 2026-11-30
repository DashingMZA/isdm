// ISDM MSI custom action: a modern folder picker for the destination-folder step.
//
// WixUI's stock BrowseDlg is the classic tree dialog from 1999 and cannot be restyled,
// so the Change button runs this instead (see isdm.wxs): a real File Explorer folder
// picker (IFileOpenDialog + FOS_PICKFOLDERS), pre-rooted at the current choice, with a
// confirmation showing the picked path. On OK it retargets INSTALLFOLDER directly,
// exactly as if the path had been typed: WIXUI_INSTALLDIR keeps naming the directory
// ("INSTALLFOLDER"), so the stock Next-button events validate and commit unchanged.
//
// Failures never abort the install: they show a message and leave the user on the
// dialog to retry. Build (MSVC x64, static CRT so no redist is needed at install time):
//   vcvars64 && cl /nologo /LD /O2 /MT /EHsc IsdmBrowseFolder.cpp
//     /link /OUT:IsdmBrowseFolder.dll msi.lib ole32.lib shell32.lib uuid.lib user32.lib
// The built DLL is committed next to this file so machines without a C++ toolchain
// can still build the MSI (same as packaging/icons/isdm.ico).

#include <windows.h>
#include <msi.h>
#include <msiquery.h>
#include <shobjidl.h>
#include <string>

namespace {

const wchar_t kProperty[] = L"INSTALLFOLDER";
const wchar_t kTitle[] = L"ISDM";

bool GetMsiProperty(MSIHANDLE hInstall, const wchar_t* name, std::wstring& out) {
    wchar_t buf[4096];
    DWORD len = static_cast<DWORD>(std::size(buf));
    const UINT r = MsiGetPropertyW(hInstall, name, buf, &len);
    if (r != ERROR_SUCCESS) {
        return false;
    }
    out.assign(buf, len);
    return true;
}

}  // namespace

extern "C" __declspec(dllexport) UINT __stdcall BrowseInstallFolder(MSIHANDLE hInstall) {
    // Immediate custom actions from the UI sequence run on MSI's STA UI thread, which is
    // what IFileOpenDialog needs. If COM is already initialized another way, proceed: the
    // dialog creation below is what actually decides.
    const HRESULT comInit = CoInitializeEx(nullptr, COINIT_APARTMENTTHREADED | COINIT_DISABLE_OLE1DDE);
    const bool comOurs = SUCCEEDED(comInit);

    IFileOpenDialog* dialog = nullptr;
    if (FAILED(CoCreateInstance(CLSID_FileOpenDialog, nullptr, CLSCTX_INPROC_SERVER,
                                IID_PPV_ARGS(&dialog)))) {
        MessageBoxW(nullptr, L"Could not open the folder picker on this system.",
                    kTitle, MB_OK | MB_ICONWARNING);
    } else {
        DWORD opts = 0;
        if (SUCCEEDED(dialog->GetOptions(&opts))) {
            dialog->SetOptions(opts | FOS_PICKFOLDERS | FOS_FORCEFILESYSTEM);
        }
        dialog->SetTitle(L"Select the ISDM install folder");
        dialog->SetOkButtonLabel(L"Select Folder");
        std::wstring current;
        if (GetMsiProperty(hInstall, kProperty, current) && !current.empty()) {
            IShellItem* start = nullptr;
            if (SUCCEEDED(SHCreateItemFromParsingName(current.c_str(), nullptr,
                                                      IID_PPV_ARGS(&start)))) {
                dialog->SetFolder(start);
                start->Release();
            }
        }
        const HRESULT shown = dialog->Show(nullptr);
        if (shown == HRESULT_FROM_WIN32(ERROR_CANCELLED)) {
            // No pick, no change; the install dialog stays as it was.
        } else if (SUCCEEDED(shown)) {
            IShellItem* picked = nullptr;
            wchar_t* path = nullptr;
            if (SUCCEEDED(dialog->GetResult(&picked)) &&
                SUCCEEDED(picked->GetDisplayName(SIGDN_FILESYSPATH, &path))) {
                std::wstring confirm = L"Install to:\n";
                confirm += path;
                if (MessageBoxW(nullptr, confirm.c_str(), kTitle,
                                MB_OKCANCEL | MB_ICONQUESTION) == IDOK &&
                    MsiSetPropertyW(hInstall, kProperty, path) != ERROR_SUCCESS) {
                    MessageBoxW(nullptr, L"Could not set the install folder.",
                                kTitle, MB_OK | MB_ICONWARNING);
                }
                CoTaskMemFree(path);
                picked->Release();
            }
        } else {
            MessageBoxW(nullptr, L"Could not open the folder picker on this system.",
                        kTitle, MB_OK | MB_ICONWARNING);
        }
        dialog->Release();
    }

    if (comOurs) {
        CoUninitialize();
    }
    // Always success: a failed pick must leave the user on the dialog, never abort setup.
    return ERROR_SUCCESS;
}
