// @capgo/capacitor-updater has no Capacitor 9 release yet. No-op stand-in for the example app until it does.
const CapacitorUpdater = {
  notifyAppReady: async () => undefined,
};
import { Capacitor } from '@capacitor/core';
import './style.css';
import { Auto } from '@capgo/capacitor-auto';

const output = document.getElementById('plugin-output');
const templateTitleInput = document.getElementById('template-title');
const setTemplateButton = document.getElementById('set-template');
const setTabTemplateButton = document.getElementById('set-tab-template');
const presentAlertButton = document.getElementById('present-alert');
const dismissAlertButton = document.getElementById('dismiss-alert');
const availabilityButton = document.getElementById('check-availability');
const versionButton = document.getElementById('get-version');

const setOutput = (value) => {
  output.textContent = typeof value === 'string' ? value : JSON.stringify(value, null, 2);
};

Auto.addListener('connectionChanged', (event) => {
  setOutput({ event: 'connectionChanged', ...event });
});

Auto.addListener('carAction', (event) => {
  setOutput({ event: 'carAction', ...event });
});

setTabTemplateButton.addEventListener('click', async () => {
  try {
    await Auto.setTabTemplate({
      activeTabId: 'home',
      tabs: [
        {
          id: 'home',
          title: 'Home',
          icon: 'house',
          template: {
            title: 'Home',
            sections: [
              {
                header: 'Home actions',
                items: [
                  {
                    id: 'home-action',
                    title: 'Home action',
                    payload: { source: 'example-app' },
                  },
                ],
              },
            ],
          },
        },
        {
          id: 'favorites',
          title: 'Favorites',
          icon: 'star',
          template: {
            title: 'Favorites',
            sections: [
              {
                header: 'Saved items',
                items: [
                  {
                    id: 'favorite-action',
                    title: 'Favorite action',
                    payload: { source: 'example-app' },
                  },
                ],
              },
            ],
          },
        },
      ],
    });
    setOutput('Tab template sent to the car bridge.');
  } catch (error) {
    setOutput(`Error: ${error?.message ?? error}`);
  }
});

presentAlertButton.addEventListener('click', async () => {
  try {
    await Auto.presentAlert({
      id: 'example-confirm',
      title: 'Confirm action',
      message: 'Send the example action to the phone app?',
      actions: [
        { id: 'confirm', title: 'Confirm', style: 'default' },
        { id: 'cancel', title: 'Cancel', style: 'cancel' },
      ],
    });
    setOutput('Alert requested on the car bridge.');
  } catch (error) {
    setOutput(`Error: ${error?.message ?? error}`);
  }
});

dismissAlertButton.addEventListener('click', async () => {
  try {
    await Auto.dismissAlert();
    setOutput('Alert dismiss requested on the car bridge.');
  } catch (error) {
    setOutput(`Error: ${error?.message ?? error}`);
  }
});

setTemplateButton.addEventListener('click', async () => {
  try {
    await Auto.setRootTemplate({
      title: templateTitleInput.value,
      sections: [
        {
          header: 'Actions',
          items: [
            {
              id: 'primary-action',
              title: 'Primary action',
              subtitle: 'Tap this row on the car display',
              payload: { source: 'example-app' },
            },
          ],
        },
      ],
    });
    setOutput('Template sent to the car bridge.');
  } catch (error) {
    setOutput(`Error: ${error?.message ?? error}`);
  }
});

availabilityButton.addEventListener('click', async () => {
  try {
    const result = await Auto.isAvailable();
    setOutput(result);
  } catch (error) {
    setOutput(`Error: ${error?.message ?? error}`);
  }
});

versionButton.addEventListener('click', async () => {
  try {
    const result = await Auto.getPluginVersion();
    setOutput(result);
  } catch (error) {
    setOutput(`Error: ${error?.message ?? error}`);
  }
});

if (Capacitor.isNativePlatform()) {
  CapacitorUpdater.notifyAppReady().catch((error) => {
    console.error('Capgo notifyAppReady failed', error);
  });
}
