import JSZip from 'jszip';
import { ANDROID_PHASE1_FILES } from '../data/androidProject';

export async function downloadAndroidProjectZip(): Promise<void> {
  const zip = new JSZip();
  const root = zip.folder('NEXUSLauncher-v1.0');
  if (!root) {
    throw new Error('Could not initialize zip archive');
  }

  for (const file of ANDROID_PHASE1_FILES) {
    root.file(file.path, file.content);
  }

  const blob = await zip.generateAsync({ type: 'blob' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = 'NEXUSLauncher-v1.0-AndroidStudio.zip';
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}
