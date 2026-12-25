package com.prof18.klead.internal.extractors

import com.prof18.klead.extractors.Extractor
import com.prof18.klead.extractors.ExtractorResult
import com.prof18.klead.internal.extractors.site.AbcNewsProfile
import com.prof18.klead.internal.extractors.site.AlJazeeraProfile
import com.prof18.klead.internal.extractors.site.AndroidAuthorityProfile
import com.prof18.klead.internal.extractors.site.AndroidPoliceProfile
import com.prof18.klead.internal.extractors.site.AnsaProfile
import com.prof18.klead.internal.extractors.site.ApXmlProfile
import com.prof18.klead.internal.extractors.site.ApostoNewsletterProfile
import com.prof18.klead.internal.extractors.site.ArmNewsroomProfile
import com.prof18.klead.internal.extractors.site.ArsTechnicaProfile
import com.prof18.klead.internal.extractors.site.AthleticNewsletterProfile
import com.prof18.klead.internal.extractors.site.AxiosProfile
import com.prof18.klead.internal.extractors.site.BBCProfile
import com.prof18.klead.internal.extractors.site.BeehiivProfile
import com.prof18.klead.internal.extractors.site.BloggerProfile
import com.prof18.klead.internal.extractors.site.BlueskyProfile
import com.prof18.klead.internal.extractors.site.BntNewsProfile
import com.prof18.klead.internal.extractors.site.BrendanGreggProfile
import com.prof18.klead.internal.extractors.site.BusinessInsiderProfile
import com.prof18.klead.internal.extractors.site.BuzzFeedProfile
import com.prof18.klead.internal.extractors.site.ChatGptExtractor
import com.prof18.klead.internal.extractors.site.ChipProfile
import com.prof18.klead.internal.extractors.site.CitynewsProfile
import com.prof18.klead.internal.extractors.site.CnBetaProfile
import com.prof18.klead.internal.extractors.site.CorriereProfile
import com.prof18.klead.internal.extractors.site.DDayProfile
import com.prof18.klead.internal.extractors.site.DagelijkseStandaardProfile
import com.prof18.klead.internal.extractors.site.DaringFireballProfile
import com.prof18.klead.internal.extractors.site.DetikProfile
import com.prof18.klead.internal.extractors.site.DexertoProfile
import com.prof18.klead.internal.extractors.site.DiyPhotographyProfile
import com.prof18.klead.internal.extractors.site.DvadesetCetiriSataProfile
import com.prof18.klead.internal.extractors.site.DwProfile
import com.prof18.klead.internal.extractors.site.ElementorArchiveProfile
import com.prof18.klead.internal.extractors.site.EntrepreneurProfile
import com.prof18.klead.internal.extractors.site.FinanzenProfile
import com.prof18.klead.internal.extractors.site.FortuneProfile
import com.prof18.klead.internal.extractors.site.FramerProfile
import com.prof18.klead.internal.extractors.site.FutureProfile
import com.prof18.klead.internal.extractors.site.GameSpotProfile
import com.prof18.klead.internal.extractors.site.GamingBoltProfile
import com.prof18.klead.internal.extractors.site.GamingOnLinuxProfile
import com.prof18.klead.internal.extractors.site.GeopopProfile
import com.prof18.klead.internal.extractors.site.GitHubBlogProfile
import com.prof18.klead.internal.extractors.site.GitHubProfile
import com.prof18.klead.internal.extractors.site.GitwebProfile
import com.prof18.klead.internal.extractors.site.GolemProfile
import com.prof18.klead.internal.extractors.site.GoogleBlogProfile
import com.prof18.klead.internal.extractors.site.GrawlixComicProfile
import com.prof18.klead.internal.extractors.site.GsmArenaProfile
import com.prof18.klead.internal.extractors.site.GuardianNewsletterProfile
import com.prof18.klead.internal.extractors.site.GuardianProfile
import com.prof18.klead.internal.extractors.site.HackerNewsProfile
import com.prof18.klead.internal.extractors.site.HashnodeProfile
import com.prof18.klead.internal.extractors.site.HdMotoriProfile
import com.prof18.klead.internal.extractors.site.HearstProfile
import com.prof18.klead.internal.extractors.site.IPhoneItaliaProfile
import com.prof18.klead.internal.extractors.site.ISpazioProfile
import com.prof18.klead.internal.extractors.site.IlFattoQuotidianoProfile
import com.prof18.klead.internal.extractors.site.IlPostProfile
import com.prof18.klead.internal.extractors.site.IlSole24OreProfile
import com.prof18.klead.internal.extractors.site.IndependentProfile
import com.prof18.klead.internal.extractors.site.InfluencerMarketingHubProfile
import com.prof18.klead.internal.extractors.site.InteriaProfile
import com.prof18.klead.internal.extractors.site.IurySouzaProfile
import com.prof18.klead.internal.extractors.site.IxbtProfile
import com.prof18.klead.internal.extractors.site.JetBrainsBlogProfile
import com.prof18.klead.internal.extractors.site.JianshuProfile
import com.prof18.klead.internal.extractors.site.KarakartalProfile
import com.prof18.klead.internal.extractors.site.KommersantProfile
import com.prof18.klead.internal.extractors.site.KurucInfoProfile
import com.prof18.klead.internal.extractors.site.LessWrongProfile
import com.prof18.klead.internal.extractors.site.LucumrProfile
import com.prof18.klead.internal.extractors.site.MacRumorsProfile
import com.prof18.klead.internal.extractors.site.MacStoriesProfile
import com.prof18.klead.internal.extractors.site.MaggieAppletonProfile
import com.prof18.klead.internal.extractors.site.MashableProfile
import com.prof18.klead.internal.extractors.site.MastodonProfile
import com.prof18.klead.internal.extractors.site.MediumProfile
import com.prof18.klead.internal.extractors.site.MetropolesProfile
import com.prof18.klead.internal.extractors.site.MinecraftProfile
import com.prof18.klead.internal.extractors.site.MinuteMediaSiProfile
import com.prof18.klead.internal.extractors.site.Motor1Profile
import com.prof18.klead.internal.extractors.site.MotorsportProfile
import com.prof18.klead.internal.extractors.site.NASAProfile
import com.prof18.klead.internal.extractors.site.NTvProfile
import com.prof18.klead.internal.extractors.site.NilCoalescingProfile
import com.prof18.klead.internal.extractors.site.NineToFiveProfile
import com.prof18.klead.internal.extractors.site.NintendoEverythingProfile
import com.prof18.klead.internal.extractors.site.NixersNewsletterProfile
import com.prof18.klead.internal.extractors.site.NprProfile
import com.prof18.klead.internal.extractors.site.NuNlProfile
import com.prof18.klead.internal.extractors.site.ObsidianPublishProfile
import com.prof18.klead.internal.extractors.site.OpenNetProfile
import com.prof18.klead.internal.extractors.site.PhoneArenaProfile
import com.prof18.klead.internal.extractors.site.PhysOrgProfile
import com.prof18.klead.internal.extractors.site.PianetaBasketProfile
import com.prof18.klead.internal.extractors.site.PinterestProfile
import com.prof18.klead.internal.extractors.site.PolsatNewsProfile
import com.prof18.klead.internal.extractors.site.PopCultureProfile
import com.prof18.klead.internal.extractors.site.ProthomAloProfile
import com.prof18.klead.internal.extractors.site.RealtorProfile
import com.prof18.klead.internal.extractors.site.RedditProfile
import com.prof18.klead.internal.extractors.site.ReutersProfile
import com.prof18.klead.internal.extractors.site.RockstarGamesProfile
import com.prof18.klead.internal.extractors.site.RollingStoneProfile
import com.prof18.klead.internal.extractors.site.ScpWikiProfile
import com.prof18.klead.internal.extractors.site.SecProfile
import com.prof18.klead.internal.extractors.site.SimonWillisonProfile
import com.prof18.klead.internal.extractors.site.SkyTg24Profile
import com.prof18.klead.internal.extractors.site.SmartWorldProfile
import com.prof18.klead.internal.extractors.site.SocketProfile
import com.prof18.klead.internal.extractors.site.SpiceworksProfile
import com.prof18.klead.internal.extractors.site.SpiegelProfile
import com.prof18.klead.internal.extractors.site.SportskeedaProfile
import com.prof18.klead.internal.extractors.site.StatistaProfile
import com.prof18.klead.internal.extractors.site.SteamPartnerEventExtractor
import com.prof18.klead.internal.extractors.site.StripeDocsProfile
import com.prof18.klead.internal.extractors.site.SubstackProfile
import com.prof18.klead.internal.extractors.site.SupercarBlondieProfile
import com.prof18.klead.internal.extractors.site.TechCrunchProfile
import com.prof18.klead.internal.extractors.site.TheHinduProfile
import com.prof18.klead.internal.extractors.site.TheNewHumanitarianProfile
import com.prof18.klead.internal.extractors.site.TheNewStackProfile
import com.prof18.klead.internal.extractors.site.TimesOfIndiaProfile
import com.prof18.klead.internal.extractors.site.TomshwProfile
import com.prof18.klead.internal.extractors.site.TrtHaberProfile
import com.prof18.klead.internal.extractors.site.TunjidProfile
import com.prof18.klead.internal.extractors.site.UltimateGuitarProfile
import com.prof18.klead.internal.extractors.site.ValnetProfile
import com.prof18.klead.internal.extractors.site.VarietyProfile
import com.prof18.klead.internal.extractors.site.VectorWireProfile
import com.prof18.klead.internal.extractors.site.VoxProfile
import com.prof18.klead.internal.extractors.site.WallStreetJournalExtractor
import com.prof18.klead.internal.extractors.site.WikipediaExtractor
import com.prof18.klead.internal.extractors.site.WixBlogProfile
import com.prof18.klead.internal.extractors.site.WordPressFamilyProfile
import com.prof18.klead.internal.extractors.site.XProfile
import kotlinx.coroutines.CancellationException

internal class ExtractorRegistry(private val extractors: List<Extractor> = DefaultExtractors.all) {
    fun resolve(context: DomExtractorContext, checkCancelled: () -> Unit = {}): List<Extractor> =
        matchingExtractors(context, checkCancelled)
            .sortedWith(compareByDescending<Extractor> { it.priority }.thenBy { it.id })
            .toList()

    fun extract(context: DomExtractorContext): ExtractorResult? = extract(context, resolve(context))

    fun extract(
        context: DomExtractorContext,
        extractors: List<Extractor>,
        checkCancelled: () -> Unit = {},
    ): ExtractorResult? {
        for (extractor in extractors) {
            checkCancelled()
            val result = failingAsNull {
                if (extractor is DomExtractor) {
                    extractor.extract(context)
                } else {
                    extractor.extract(context.publicContext)
                }
            }
            if (result != null) {
                return result
            }
        }
        return null
    }

    private fun matchingExtractors(context: DomExtractorContext, checkCancelled: () -> Unit): Sequence<Extractor> =
        extractors
            .asSequence()
            .filter { extractor ->
                checkCancelled()
                failingAsNull {
                    if (extractor is DomExtractor) {
                        extractor.matches(context)
                    } else {
                        extractor.matches(context.publicContext)
                    }
                } == true
            }
}

// Extractors read hostile page markup (and any page can claim a site via its canonical URL), so an
// extractor step that throws counts as not matching (or as doing nothing) and generic extraction takes over.
internal inline fun <T> failingAsNull(block: () -> T): T? = runCatching(block).getOrElse { error ->
    if (error is CancellationException) throw error
    null
}

internal object DefaultExtractors {
    val all: List<Extractor> = listOf(
        WikipediaExtractor,
        TunjidProfile,
        ApostoNewsletterProfile,
        ApXmlProfile,
        Motor1Profile,
        MotorsportProfile,
        MinuteMediaSiProfile,
        PhoneArenaProfile,
        GsmArenaProfile,
        SmartWorldProfile,
        PhysOrgProfile,
        ArmNewsroomProfile,
        AndroidAuthorityProfile,
        AndroidPoliceProfile,
        InteriaProfile,
        RollingStoneProfile,
        PopCultureProfile,
        ValnetProfile,
        VarietyProfile,
        HearstProfile,
        GameSpotProfile,
        GamingOnLinuxProfile,
        AxiosProfile,
        BusinessInsiderProfile,
        MashableProfile,
        IndependentProfile,
        InfluencerMarketingHubProfile,
        BBCProfile,
        BntNewsProfile,
        UltimateGuitarProfile,
        AbcNewsProfile,
        NprProfile,
        NuNlProfile,
        SpiceworksProfile,
        SpiegelProfile,
        NilCoalescingProfile,
        BuzzFeedProfile,
        FortuneProfile,
        EntrepreneurProfile,
        FinanzenProfile,
        CnBetaProfile,
        JianshuProfile,
        MetropolesProfile,
        FutureProfile,
        ArsTechnicaProfile,
        ChatGptExtractor,
        ChipProfile,
        DetikProfile,
        DexertoProfile,
        GitHubBlogProfile,
        GitHubProfile,
        GitwebProfile,
        GamingBoltProfile,
        GolemProfile,
        GrawlixComicProfile,
        MinecraftProfile,
        RockstarGamesProfile,
        NintendoEverythingProfile,
        NixersNewsletterProfile,
        GuardianProfile,
        GuardianNewsletterProfile,
        AthleticNewsletterProfile,
        XProfile,
        HackerNewsProfile,
        HashnodeProfile,
        MastodonProfile,
        BlueskyProfile,
        MediumProfile,
        RealtorProfile,
        RedditProfile,
        ReutersProfile,
        StripeDocsProfile,
        SupercarBlondieProfile,
        SteamPartnerEventExtractor,
        StatistaProfile,
        WallStreetJournalExtractor,
        ObsidianPublishProfile,
        OpenNetProfile,
        SocketProfile,
        SportskeedaProfile,
        ElementorArchiveProfile,
        FramerProfile,
        WixBlogProfile,
        ScpWikiProfile,
        SecProfile,
        SimonWillisonProfile,
        LucumrProfile,
        BrendanGreggProfile,
        SkyTg24Profile,
        LessWrongProfile,
        MaggieAppletonProfile,
        BloggerProfile,
        JetBrainsBlogProfile,
        KarakartalProfile,
        KommersantProfile,
        KurucInfoProfile,
        IlPostProfile,
        IlSole24OreProfile,
        IxbtProfile,
        IurySouzaProfile,
        DaringFireballProfile,
        DwProfile,
        NTvProfile,
        GoogleBlogProfile,
        SubstackProfile,
        BeehiivProfile,
        CitynewsProfile,
        CorriereProfile,
        IlFattoQuotidianoProfile,
        GeopopProfile,
        AlJazeeraProfile,
        DvadesetCetiriSataProfile,
        AnsaProfile,
        IPhoneItaliaProfile,
        ISpazioProfile,
        HdMotoriProfile,
        DDayProfile,
        DiyPhotographyProfile,
        ProthomAloProfile,
        DagelijkseStandaardProfile,
        TechCrunchProfile,
        TheHinduProfile,
        TheNewHumanitarianProfile,
        TheNewStackProfile,
        TimesOfIndiaProfile,
        TomshwProfile,
        TrtHaberProfile,
        VectorWireProfile,
        VoxProfile,
        PianetaBasketProfile,
        PinterestProfile,
        PolsatNewsProfile,
        MacRumorsProfile,
        MacStoriesProfile,
        NASAProfile,
        NineToFiveProfile,
        WordPressFamilyProfile,
    )
}
