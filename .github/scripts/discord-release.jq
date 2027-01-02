def display($text): {type: 10, content: $text};
def separator: {type: 14, divider: true, spacing: 1};
def link($label; $url): {type: 2, style: 5, label: $label, url: $url};

# Co-author trailers have no login. Match their email to a linked author
# in this release or extract the login from a GitHub private address.
def contributors:
  [inputs.commits[]] as $commits
  | INDEX($commits[] | select(.author.login and .commit.author.email);
          .commit.author.email | ascii_downcase) as $by_email
  | [
      ($commits[] | select(.author.type == "User") | .author.login),
      ($commits[].commit.message
       | scan("(?im)^co-authored-by:[ \\t]+[^<\\r\\n]*<([^>\\r\\n]+)>")
       | .[0] as $email
       | $by_email[$email | ascii_downcase].author as $author
       | if $author then ($author | select(.type == "User") | .login)
         else ($email | capture("^(?:[0-9]+\\+)?(?<login>[a-z0-9-]+)@users\\.noreply\\.github\\.com$"; "i").login)
         end)
    ]
  | map(select(. != null and (test("Bot$|\\[bot\\]$") | not)))
  | unique_by(ascii_downcase) | join(", ");

def units: explode | map(if . > 65535 then 2 else 1 end) | add // 0;
def shorten($limit):
  if length <= $limit and units <= $limit then .
  else
    .[:($limit - 3)] | explode
    | [label $done | foreach .[] as $char (0;
        . + (if $char > 65535 then 2 else 1 end);
        if . > $limit - 3 then break $done else $char end)]
    | implode + "..."
  end;

[.assets[] | . as $asset
  | .name | capture("-(?<loader>fabric|neoforge)\\+MC-(?<mc>.+[0-9])\\.jar$"; "i")
  | {loader: (if (.loader | ascii_downcase) == "fabric" then "Fabric" else "NeoForge" end),
     mc, url: $asset.browser_download_url}
] as $jars
| ($jars | map(.mc) | unique) as $versions
| (if .prerelease then "Beta" else "Stable" end) as $channel
| (if .prerelease then "1583819168355057714" else "1406607918609993748" end) as $role
| (if ($versions | length) > 0 then "  •  Minecraft " + ($versions | join(", ")) else "" end) as $minecraft
| display("## Wynntils \(.tag_name)\n<@&\($role)>  •  **\($channel)**\($minecraft)\n-# Released <t:\(.published_at | fromdateiso8601):D>") as $header
| display("-# [Wynntils on GitHub](https://github.com/Wynntils/Wynntils)") as $footer
| (if ($jars | length) > 0 then [display("### Downloads")] else [] end) as $downloads
| (4000 - ([$header, $footer, $downloads[]] | map(.content | units) | add)) as $available
| contributors as $names
| (if ($names | units) <= $available - 100 then $names else "" end) as $credits
| ((.body // "") | gsub("\\r"; "")
   | sub("^## \\[[^\\n]+\\]\\(https://github.com/Wynntils/Wynntils/compare/[^\\n]+\\n?"; "")
   | gsub("^\\s+|\\s+$"; "") | shorten($available - ($credits | units))) as $notes
| [
    (if $notes != "" then {label: "Changelog", components: [display($notes)]} else empty end),
    (if $credits != "" then {label: "Contributors", components: [display($credits)]} else empty end)
  ] as $items
| {
  flags: 32768,
  allowed_mentions: {parse: [], roles: [$role]},
  components: [{
    type: 17,
    accent_color: (if .prerelease then 15901249 else 3066993 end),
    components: [
      {
        type: 9,
        components: [$header],
        accessory: {
          type: 11,
          size: 2,
          media: {url: "attachment://logo.png"},
          description: "Wynntils"
        }
      },
      separator,
      (if ($items | length) > 0 then {type: 24, items: $items}, separator else empty end),
      $downloads[],
      {
        type: 1,
        components: [
          ($jars[:4][] | link(.loader + (if ($versions | length) > 1 then " " + .mc else "" end); .url)),
          link("Full release notes"; .html_url)
        ]
      },
      $footer
    ]
  }]
}
