import { defineConfig } from 'astro/config';
import starlight from '@astrojs/starlight';
import starlightLinksValidator from 'starlight-links-validator';

export default defineConfig({
  site: 'https://docs.martelstudios.net',
  // The dev server only serves files under website/ by default, and the pictures live in docs/images
  vite: { server: { fs: { allow: ['..'] } } },
  integrations: [
    starlight({
      title: 'OpenSeries',
      description: 'Documentation of OpenQuests and the OpenSeries mods for Hytale.',
      logo: { src: './src/assets/logo.png', alt: '' },
      favicon: '/favicon.png',
      customCss: ['./src/styles/theme.css'],
      editLink: { baseUrl: 'https://github.com/MartelStudios/OpenQuests/edit/main/website/' },
      social: [
        { icon: 'discord', label: 'Discord', href: 'https://discord.gg/vtgfpA9nPQ' },
        { icon: 'github', label: 'GitHub', href: 'https://github.com/MartelStudios/OpenQuests' },
      ],
      plugins: [starlightLinksValidator()],
      sidebar: [
        {
          label: 'Start here',
          items: ['start-here/installation', 'start-here/first-quest', 'start-here/examples'],
        },
        {
          label: 'Tutorials',
          items: [
            'tutorials/first-dialogue',
            'tutorials/first-theme',
            'tutorials/first-settings-page',
            'tutorials/first-quest-type',
            { label: 'Your first screen', link: '/opennavigation/getting-started/' },
          ],
        },
        {
          label: 'OpenQuests',
          items: [
            'openquests/how-it-works',
            'openquests/quest-types',
            'openquests/composite-quests',
            'openquests/assignments',
            'openquests/scopes',
            'openquests/rewards',
            'openquests/constraints',
            'openquests/texts',
            'openquests/visibility',
            'openquests/chapters',
            'openquests/tracker',
            'openquests/commands',
          ],
        },
        {
          label: 'OpenDialogues',
          items: [
            'opendialogues/writing-dialogues',
            'opendialogues/routers',
            'opendialogues/characters',
            'opendialogues/displays',
            'opendialogues/commands',
          ],
        },
        {
          label: 'OpenQuests Dialogues',
          items: [
            'openquests-dialogues/overview',
            'openquests-dialogues/quest-types',
            'openquests-dialogues/actions-and-conditions',
          ],
        },
        {
          label: 'Interface',
          items: [
            'interface/openmenu',
            'interface/opensettings',
            'interface/opennotifications',
            'interface/themes',
          ],
        },
        {
          label: 'Packs and integrations',
          items: [
            'integrations/adventure-quests',
            'integrations/mmoskilltree',
            'integrations/living-world-quests',
            'integrations/cozy-fishing-quests',
          ],
        },
        {
          label: 'OpenNavigation',
          items: ['opennavigation/getting-started', 'opennavigation/routes'],
        },
        {
          label: 'Running a server',
          items: ['server/storage', 'server/several-servers', 'server/updating-to-v6'],
        },
        {
          label: 'Developers',
          items: ['developers/java-api', 'developers/extending'],
        },
      ],
    }),
  ],
});
